-- ============================================================================
-- SmartPark - Parking Entry/Exit Sessions Migration
-- Migration: 005_parking_sessions.sql
-- ============================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'session_status') THEN
        CREATE TYPE public.session_status AS ENUM (
            'ACTIVE',
            'COMPLETED',
            'CANCELLED'
        );
    END IF;
END
$$;

CREATE TABLE public.parking_sessions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reservation_id  UUID NOT NULL UNIQUE REFERENCES public.reservations(id) ON DELETE RESTRICT,
    facility_id     UUID NOT NULL REFERENCES public.parking_facilities(id) ON DELETE RESTRICT,
    slot_id         UUID NOT NULL REFERENCES public.parking_slots(id) ON DELETE RESTRICT,
    vehicle_id      UUID NOT NULL REFERENCES public.vehicles(id) ON DELETE RESTRICT,
    operator_id     UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    entry_time      TIMESTAMPTZ NOT NULL DEFAULT now(),
    exit_time       TIMESTAMPTZ,
    status          public.session_status NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_session_exit_after_entry CHECK (exit_time IS NULL OR exit_time >= entry_time)
);

CREATE INDEX idx_parking_sessions_facility_id ON public.parking_sessions(facility_id);
CREATE INDEX idx_parking_sessions_slot_id ON public.parking_sessions(slot_id);
CREATE INDEX idx_parking_sessions_status ON public.parking_sessions(status);

CREATE TRIGGER trg_parking_sessions_updated_at
    BEFORE UPDATE ON public.parking_sessions
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

ALTER TABLE public.parking_sessions ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Owners view facility sessions; customers view own"
    ON public.parking_sessions FOR SELECT
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_facilities pf
            WHERE pf.id = parking_sessions.facility_id
              AND pf.owner_id = auth.uid()
        )
        OR EXISTS (
            SELECT 1 FROM public.reservations r
            WHERE r.id = parking_sessions.reservation_id
              AND r.customer_id = auth.uid()
        )
    );

GRANT SELECT, INSERT, UPDATE ON public.parking_sessions TO authenticated;
