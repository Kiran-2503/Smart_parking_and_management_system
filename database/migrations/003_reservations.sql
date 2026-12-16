-- ============================================================================
-- SmartPark - Parking Reservations Migration
-- Migration: 003_reservations.sql
-- ============================================================================

-- Required for GIST exclusion constraint on (slot_id, tstzrange)
CREATE EXTENSION IF NOT EXISTS btree_gist;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'reservation_status') THEN
        CREATE TYPE public.reservation_status AS ENUM (
            'PENDING',
            'CONFIRMED',
            'CANCELLED',
            'EXPIRED',
            'COMPLETED'
        );
    END IF;
END
$$;

CREATE TABLE public.reservations (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id        UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    facility_id        UUID NOT NULL REFERENCES public.parking_facilities(id) ON DELETE RESTRICT,
    slot_id            UUID NOT NULL REFERENCES public.parking_slots(id) ON DELETE RESTRICT,
    vehicle_id         UUID NOT NULL REFERENCES public.vehicles(id) ON DELETE RESTRICT,
    start_time         TIMESTAMPTZ NOT NULL,
    end_time           TIMESTAMPTZ NOT NULL,
    status             public.reservation_status NOT NULL DEFAULT 'CONFIRMED',
    booking_reference  TEXT NOT NULL UNIQUE,
    notes              TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_reservation_time_window CHECK (end_time > start_time),
    CONSTRAINT ex_no_overlapping_reservations EXCLUDE USING gist (
        slot_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
    ) WHERE (status IN ('PENDING', 'CONFIRMED'))
);

CREATE INDEX idx_reservations_customer_id ON public.reservations(customer_id);
CREATE INDEX idx_reservations_facility_id ON public.reservations(facility_id);
CREATE INDEX idx_reservations_slot_id ON public.reservations(slot_id);
CREATE INDEX idx_reservations_status ON public.reservations(status);

CREATE TRIGGER trg_reservations_updated_at
    BEFORE UPDATE ON public.reservations
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

ALTER TABLE public.reservations ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Customers can view own reservations; owners view facility reservations"
    ON public.reservations FOR SELECT
    USING (
        customer_id = auth.uid()
        OR public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_facilities pf
            WHERE pf.id = reservations.facility_id
              AND pf.owner_id = auth.uid()
        )
    );

CREATE POLICY "Customers can create their own reservations"
    ON public.reservations FOR INSERT
    WITH CHECK (customer_id = auth.uid() OR public.is_admin());

CREATE POLICY "Customers can update own reservations; admins can update any"
    ON public.reservations FOR UPDATE
    USING (customer_id = auth.uid() OR public.is_admin())
    WITH CHECK (customer_id = auth.uid() OR public.is_admin());

GRANT SELECT, INSERT, UPDATE ON public.reservations TO authenticated;
