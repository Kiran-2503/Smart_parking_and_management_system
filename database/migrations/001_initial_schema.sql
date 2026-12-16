-- ============================================================================
-- SmartPark - Initial Database Schema Migration
-- Migration: 001_initial_schema.sql
-- Target: Supabase PostgreSQL (PostgreSQL 15+)
--
-- Scope:
--   1. profiles
--   2. parking_facilities
--   3. parking_buildings
--   4. parking_floors
--   5. parking_sections
--   6. parking_slots
--
-- Notes:
--   - Uses gen_random_uuid() for UUID primary keys.
--   - Enables Row Level Security (RLS) on all application tables.
--   - Enforces least-privilege access and prevents self-assignment of admin.
--   - pricing_rule_id on parking_slots is a forward-compatible nullable UUID
--     reference; its foreign key will be added when pricing_rules is created.
-- ============================================================================

-- Ensure pgcrypto is available if needed (gen_random_uuid() is built-in on PG 13+)
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ============================================================================
-- 1. ENUM TYPES
-- ============================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'user_role') THEN
        CREATE TYPE public.user_role AS ENUM ('customer', 'owner', 'admin');
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'facility_approval_status') THEN
        CREATE TYPE public.facility_approval_status AS ENUM (
            'PENDING',
            'APPROVED',
            'REJECTED',
            'SUSPENDED',
            'CHANGES_REQUESTED'
        );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'slot_type') THEN
        CREATE TYPE public.slot_type AS ENUM (
            'STANDARD',
            'COMPACT',
            'LARGE',
            'EV',
            'ACCESSIBLE',
            'TWO_WHEELER'
        );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'slot_status') THEN
        CREATE TYPE public.slot_status AS ENUM (
            'AVAILABLE',
            'OCCUPIED',
            'RESERVED',
            'MAINTENANCE',
            'OUT_OF_SERVICE'
        );
    END IF;
END
$$;

-- ============================================================================
-- 2. UTILITY FUNCTIONS (TIMESTAMPS & AUTH HELPERS)
-- ============================================================================

-- Automatically updates updated_at on row modification.
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$;

-- Checks that a TEXT[] array contains no duplicate elements.
CREATE OR REPLACE FUNCTION public.has_unique_text_elements(arr TEXT[])
RETURNS BOOLEAN
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT cardinality(arr) = (SELECT count(DISTINCT elem) FROM unnest(arr) AS elem);
$$;

-- ============================================================================
-- 3. TABLES
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 3.1 profiles
-- Linked 1:1 to Supabase auth.users. Stores application-level identity & role.
-- ----------------------------------------------------------------------------
CREATE TABLE public.profiles (
    id          UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    role        public.user_role NOT NULL DEFAULT 'customer',
    full_name   TEXT NOT NULL CHECK (char_length(trim(full_name)) >= 1),
    phone       TEXT,
    avatar_url  TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.profiles IS
    'Application user profiles linked 1:1 to Supabase auth.users.';
COMMENT ON COLUMN public.profiles.role IS
    'User role: customer, owner, or admin. Self-assignment of admin is blocked.';

CREATE INDEX idx_profiles_role ON public.profiles(role);

CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

-- Securely checks whether the current authenticated user has the 'admin' role.
-- Defined after public.profiles because LANGUAGE sql validates table references at creation time.
-- SECURITY DEFINER + fixed search_path prevents RLS recursion on public.profiles.
CREATE OR REPLACE FUNCTION public.is_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.profiles
        WHERE id = auth.uid()
          AND role = 'admin'
    );
$$;

-- Prevent non-admin users from changing their own role or escalating to admin.
CREATE OR REPLACE FUNCTION public.prevent_role_escalation()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    -- Allow service_role / migrations (auth.uid() IS NULL) or existing admins
    IF auth.uid() IS NULL OR public.is_admin() THEN
        RETURN NEW;
    END IF;

    -- On INSERT, never allow a user to register as admin
    IF TG_OP = 'INSERT' AND NEW.role = 'admin' THEN
        RAISE EXCEPTION 'Cannot self-assign admin role.';
    END IF;

    -- On UPDATE, non-admins cannot change their role
    IF TG_OP = 'UPDATE' AND NEW.role IS DISTINCT FROM OLD.role THEN
        RAISE EXCEPTION 'Only administrators can change user roles.';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_profiles_prevent_role_escalation
    BEFORE INSERT OR UPDATE ON public.profiles
    FOR EACH ROW
    EXECUTE FUNCTION public.prevent_role_escalation();

-- Automatically create a profile when a new user signs up in auth.users.
-- Defaults to 'customer'; allows 'owner' if explicitly requested in metadata,
-- but NEVER allows 'admin' from signup metadata.
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    requested_role TEXT;
    assigned_role  public.user_role := 'customer';
    display_name   TEXT;
BEGIN
    requested_role := NEW.raw_user_meta_data ->> 'role';
    IF requested_role = 'owner' THEN
        assigned_role := 'owner';
    END IF;

    display_name := COALESCE(
        NULLIF(trim(NEW.raw_user_meta_data ->> 'full_name'), ''),
        NULLIF(trim(NEW.raw_user_meta_data ->> 'name'), ''),
        split_part(COALESCE(NEW.email, 'user'), '@', 1)
    );

    INSERT INTO public.profiles (id, role, full_name, avatar_url)
    VALUES (
        NEW.id,
        assigned_role,
        display_name,
        NEW.raw_user_meta_data ->> 'avatar_url'
    );

    RETURN NEW;
END;
$$;

CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_new_user();

-- ----------------------------------------------------------------------------
-- 3.2 parking_facilities
-- Top-level parking locations owned by an owner and approved by an admin.
-- ----------------------------------------------------------------------------
CREATE TABLE public.parking_facilities (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id         UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    name             TEXT NOT NULL CHECK (char_length(trim(name)) >= 2),
    description      TEXT,
    address          TEXT NOT NULL CHECK (char_length(trim(address)) >= 3),
    locality         TEXT,
    latitude         NUMERIC(9, 6) CHECK (latitude IS NULL OR (latitude >= -90 AND latitude <= 90)),
    longitude        NUMERIC(9, 6) CHECK (longitude IS NULL OR (longitude >= -180 AND longitude <= 180)),
    approval_status  public.facility_approval_status NOT NULL DEFAULT 'PENDING',
    operating_hours  JSONB NOT NULL DEFAULT '{}'::jsonb,
    is_24_hours      BOOLEAN NOT NULL DEFAULT false,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE public.parking_facilities IS
    'Parking facilities registered by owners and reviewed by administrators.';
COMMENT ON COLUMN public.parking_facilities.operating_hours IS
    'Structured operating hours per day of week (JSONB), used when is_24_hours is false.';

CREATE INDEX idx_parking_facilities_owner_id ON public.parking_facilities(owner_id);
CREATE INDEX idx_parking_facilities_approval_status ON public.parking_facilities(approval_status);
CREATE INDEX idx_parking_facilities_location ON public.parking_facilities(latitude, longitude)
    WHERE latitude IS NOT NULL AND longitude IS NOT NULL;

CREATE TRIGGER trg_parking_facilities_updated_at
    BEFORE UPDATE ON public.parking_facilities
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

-- Security-sensitive trigger function: prevents non-admin users from
-- transferring facility ownership or modifying approval_status.
-- Runs as SECURITY DEFINER with fixed search_path so it can safely call is_admin().
CREATE OR REPLACE FUNCTION public.protect_facility_governance()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    -- Allow service_role / migrations (auth.uid() IS NULL) or administrators
    IF auth.uid() IS NULL OR public.is_admin() THEN
        RETURN NEW;
    END IF;

    IF NEW.owner_id IS DISTINCT FROM OLD.owner_id THEN
        RAISE EXCEPTION 'Only administrators can transfer facility ownership.';
    END IF;

    IF NEW.approval_status IS DISTINCT FROM OLD.approval_status THEN
        RAISE EXCEPTION 'Only administrators can change facility approval status.';
    END IF;

    RETURN NEW;
END;
$$;

COMMENT ON FUNCTION public.protect_facility_governance() IS
    'Prevents non-admin owners from changing owner_id or approval_status on parking_facilities.';

CREATE TRIGGER trg_parking_facilities_protect_governance
    BEFORE UPDATE ON public.parking_facilities
    FOR EACH ROW
    EXECUTE FUNCTION public.protect_facility_governance();

-- ----------------------------------------------------------------------------
-- 3.3 parking_buildings
-- A facility may contain one or more buildings, each with a 3D asset reference.
-- ----------------------------------------------------------------------------
CREATE TABLE public.parking_buildings (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    facility_id      UUID NOT NULL REFERENCES public.parking_facilities(id) ON DELETE CASCADE,
    name             TEXT NOT NULL CHECK (char_length(trim(name)) >= 1),
    asset_reference  TEXT,
    template_key     TEXT,
    asset_version    INTEGER NOT NULL DEFAULT 1 CHECK (asset_version >= 1),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_building_name_per_facility UNIQUE (facility_id, name)
);

COMMENT ON TABLE public.parking_buildings IS
    'Buildings belonging to a parking facility, storing 3D building overview asset references.';

CREATE INDEX idx_parking_buildings_facility_id ON public.parking_buildings(facility_id);

CREATE TRIGGER trg_parking_buildings_updated_at
    BEFORE UPDATE ON public.parking_buildings
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 3.4 parking_floors
-- Floors within a building, each with a 3D layout reference.
-- ----------------------------------------------------------------------------
CREATE TABLE public.parking_floors (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id       UUID NOT NULL REFERENCES public.parking_buildings(id) ON DELETE CASCADE,
    floor_number      INTEGER NOT NULL,
    name              TEXT NOT NULL CHECK (char_length(trim(name)) >= 1),
    layout_reference  TEXT,
    layout_metadata   JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_floor_number_per_building UNIQUE (building_id, floor_number)
);

COMMENT ON TABLE public.parking_floors IS
    'Floors within a parking building, linked to detailed 3D floor layouts.';

CREATE INDEX idx_parking_floors_building_id ON public.parking_floors(building_id);

CREATE TRIGGER trg_parking_floors_updated_at
    BEFORE UPDATE ON public.parking_floors
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 3.5 parking_sections
-- Logical zones or sections within a floor (e.g., Zone A, EV Wing).
-- ----------------------------------------------------------------------------
CREATE TABLE public.parking_sections (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    floor_id         UUID NOT NULL REFERENCES public.parking_floors(id) ON DELETE CASCADE,
    name             TEXT NOT NULL CHECK (char_length(trim(name)) >= 1),
    layout_info      JSONB NOT NULL DEFAULT '{}'::jsonb,
    display_order    INTEGER NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_section_name_per_floor UNIQUE (floor_id, name)
);

COMMENT ON TABLE public.parking_sections IS
    'Sections or zones within a parking floor, holding section-level layout metadata.';

CREATE INDEX idx_parking_sections_floor_id ON public.parking_sections(floor_id);

CREATE TRIGGER trg_parking_sections_updated_at
    BEFORE UPDATE ON public.parking_sections
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 3.6 parking_slots
-- Individual parking spaces within a section, including 3D coordinates.
-- ----------------------------------------------------------------------------
CREATE TABLE public.parking_slots (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    section_id                UUID NOT NULL REFERENCES public.parking_sections(id) ON DELETE CASCADE,
    slot_number               TEXT NOT NULL CHECK (char_length(trim(slot_number)) >= 1),
    slot_type                 public.slot_type NOT NULL DEFAULT 'STANDARD',
    compatible_vehicle_types  TEXT[] NOT NULL DEFAULT ARRAY['CAR']::TEXT[]
                              CHECK (
                                  cardinality(compatible_vehicle_types) > 0
                                  AND array_position(compatible_vehicle_types, NULL) IS NULL
                                  AND compatible_vehicle_types <@ ARRAY[
                                      'CAR',
                                      'TWO_WHEELER',
                                      'SUV',
                                      'EV',
                                      'VAN',
                                      'TRUCK'
                                  ]::TEXT[]
                                  AND public.has_unique_text_elements(compatible_vehicle_types)
                              ),
    status                    public.slot_status NOT NULL DEFAULT 'AVAILABLE',
    pos_x                     NUMERIC(10, 3) NOT NULL DEFAULT 0,
    pos_y                     NUMERIC(10, 3) NOT NULL DEFAULT 0,
    pos_z                     NUMERIC(10, 3) NOT NULL DEFAULT 0,
    rotation_y                NUMERIC(7, 3) NOT NULL DEFAULT 0,
    width                     NUMERIC(6, 2) NOT NULL DEFAULT 2.50 CHECK (width > 0),
    length                    NUMERIC(6, 2) NOT NULL DEFAULT 5.00 CHECK (length > 0),
    pricing_rule_id           UUID,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_slot_number_per_section UNIQUE (section_id, slot_number)
);

COMMENT ON TABLE public.parking_slots IS
    'Individual parking slots with vehicle compatibility, availability status, and 3D coordinates.';
COMMENT ON COLUMN public.parking_slots.pricing_rule_id IS
    'Forward-compatible reference to pricing_rules(id); FK constraint will be added in a later migration.';

CREATE INDEX idx_parking_slots_section_id ON public.parking_slots(section_id);
CREATE INDEX idx_parking_slots_status ON public.parking_slots(status);
CREATE INDEX idx_parking_slots_type ON public.parking_slots(slot_type);

CREATE TRIGGER trg_parking_slots_updated_at
    BEFORE UPDATE ON public.parking_slots
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

-- ============================================================================
-- 4. ROW LEVEL SECURITY (RLS)
-- ============================================================================

ALTER TABLE public.profiles           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parking_facilities ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parking_buildings  ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parking_floors     ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parking_sections   ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parking_slots      ENABLE ROW LEVEL SECURITY;

-- ----------------------------------------------------------------------------
-- 4.1 profiles policies
-- ----------------------------------------------------------------------------
CREATE POLICY "Users can view their own profile"
    ON public.profiles FOR SELECT
    USING (auth.uid() = id OR public.is_admin());

CREATE POLICY "Users can insert their own non-admin profile"
    ON public.profiles FOR INSERT
    WITH CHECK (auth.uid() = id AND role IN ('customer', 'owner'));

CREATE POLICY "Users can update their own profile"
    ON public.profiles FOR UPDATE
    USING (auth.uid() = id OR public.is_admin())
    WITH CHECK (auth.uid() = id OR public.is_admin());

CREATE POLICY "Admins can delete profiles"
    ON public.profiles FOR DELETE
    USING (public.is_admin());

-- ----------------------------------------------------------------------------
-- 4.2 parking_facilities policies
-- ----------------------------------------------------------------------------
CREATE POLICY "Public can view approved facilities; owners and admins view theirs"
    ON public.parking_facilities FOR SELECT
    USING (
        approval_status = 'APPROVED'
        OR owner_id = auth.uid()
        OR public.is_admin()
    );

CREATE POLICY "Owners can create pending facilities for themselves"
    ON public.parking_facilities FOR INSERT
    WITH CHECK (
        (owner_id = auth.uid() AND approval_status = 'PENDING')
        OR public.is_admin()
    );

CREATE POLICY "Owners can update own facilities; admins can update any"
    ON public.parking_facilities FOR UPDATE
    USING (owner_id = auth.uid() OR public.is_admin())
    WITH CHECK (owner_id = auth.uid() OR public.is_admin());

CREATE POLICY "Owners can delete own facilities; admins can delete any"
    ON public.parking_facilities FOR DELETE
    USING (owner_id = auth.uid() OR public.is_admin());

-- ----------------------------------------------------------------------------
-- 4.3 parking_buildings policies
-- ----------------------------------------------------------------------------
CREATE POLICY "View buildings of approved facilities or owned facilities"
    ON public.parking_buildings FOR SELECT
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_facilities pf
            WHERE pf.id = parking_buildings.facility_id
              AND (pf.approval_status = 'APPROVED' OR pf.owner_id = auth.uid())
        )
    );

CREATE POLICY "Owners and admins can manage buildings"
    ON public.parking_buildings FOR ALL
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_facilities pf
            WHERE pf.id = parking_buildings.facility_id
              AND pf.owner_id = auth.uid()
        )
    )
    WITH CHECK (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_facilities pf
            WHERE pf.id = parking_buildings.facility_id
              AND pf.owner_id = auth.uid()
        )
    );

-- ----------------------------------------------------------------------------
-- 4.4 parking_floors policies
-- ----------------------------------------------------------------------------
CREATE POLICY "View floors of approved facilities or owned facilities"
    ON public.parking_floors FOR SELECT
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = parking_floors.building_id
              AND (pf.approval_status = 'APPROVED' OR pf.owner_id = auth.uid())
        )
    );

CREATE POLICY "Owners and admins can manage floors"
    ON public.parking_floors FOR ALL
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = parking_floors.building_id
              AND pf.owner_id = auth.uid()
        )
    )
    WITH CHECK (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = parking_floors.building_id
              AND pf.owner_id = auth.uid()
        )
    );

-- ----------------------------------------------------------------------------
-- 4.5 parking_sections policies
-- ----------------------------------------------------------------------------
CREATE POLICY "View sections of approved facilities or owned facilities"
    ON public.parking_sections FOR SELECT
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_floors pfl
            JOIN public.parking_buildings pb ON pb.id = pfl.building_id
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pfl.id = parking_sections.floor_id
              AND (pf.approval_status = 'APPROVED' OR pf.owner_id = auth.uid())
        )
    );

CREATE POLICY "Owners and admins can manage sections"
    ON public.parking_sections FOR ALL
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_floors pfl
            JOIN public.parking_buildings pb ON pb.id = pfl.building_id
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pfl.id = parking_sections.floor_id
              AND pf.owner_id = auth.uid()
        )
    )
    WITH CHECK (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_floors pfl
            JOIN public.parking_buildings pb ON pb.id = pfl.building_id
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pfl.id = parking_sections.floor_id
              AND pf.owner_id = auth.uid()
        )
    );

-- ----------------------------------------------------------------------------
-- 4.6 parking_slots policies
-- ----------------------------------------------------------------------------
CREATE POLICY "View slots of approved facilities or owned facilities"
    ON public.parking_slots FOR SELECT
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_sections ps
            JOIN public.parking_floors pfl ON pfl.id = ps.floor_id
            JOIN public.parking_buildings pb ON pb.id = pfl.building_id
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE ps.id = parking_slots.section_id
              AND (pf.approval_status = 'APPROVED' OR pf.owner_id = auth.uid())
        )
    );

CREATE POLICY "Owners and admins can manage slots"
    ON public.parking_slots FOR ALL
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_sections ps
            JOIN public.parking_floors pfl ON pfl.id = ps.floor_id
            JOIN public.parking_buildings pb ON pb.id = pfl.building_id
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE ps.id = parking_slots.section_id
              AND pf.owner_id = auth.uid()
        )
    )
    WITH CHECK (
        public.is_admin()
        OR EXISTS (
            SELECT 1
            FROM public.parking_sections ps
            JOIN public.parking_floors pfl ON pfl.id = ps.floor_id
            JOIN public.parking_buildings pb ON pb.id = pfl.building_id
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE ps.id = parking_slots.section_id
              AND pf.owner_id = auth.uid()
        )
    );

-- ============================================================================
-- 5. SUPABASE GRANTS & FUNCTION EXECUTION PERMISSIONS
-- ============================================================================

-- Restrict trigger functions from direct execution by PUBLIC
REVOKE ALL ON FUNCTION public.prevent_role_escalation() FROM PUBLIC;
REVOKE ALL ON FUNCTION public.handle_new_user() FROM PUBLIC;
REVOKE ALL ON FUNCTION public.protect_facility_governance() FROM PUBLIC;

-- Allow anon and authenticated roles to invoke is_admin() inside RLS policies
REVOKE ALL ON FUNCTION public.is_admin() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.is_admin() TO anon, authenticated;

-- Table-level grants (row-level access is still enforced by RLS policies)
GRANT SELECT, INSERT, UPDATE, DELETE ON public.profiles TO authenticated;

GRANT SELECT ON
    public.parking_facilities,
    public.parking_buildings,
    public.parking_floors,
    public.parking_sections,
    public.parking_slots
TO anon, authenticated;

GRANT INSERT, UPDATE, DELETE ON
    public.parking_facilities,
    public.parking_buildings,
    public.parking_floors,
    public.parking_sections,
    public.parking_slots
TO authenticated;
