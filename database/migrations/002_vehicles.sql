-- ============================================================================
-- SmartPark - Customer Vehicles Migration
-- Migration: 002_vehicles.sql
-- ============================================================================

CREATE TABLE public.vehicles (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id          UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    registration_number  TEXT NOT NULL CHECK (char_length(trim(registration_number)) >= 2),
    vehicle_type         TEXT NOT NULL CHECK (
                             vehicle_type IN ('CAR', 'TWO_WHEELER', 'SUV', 'EV', 'VAN', 'TRUCK')
                         ),
    make                 TEXT,
    model                TEXT,
    color                TEXT,
    is_ev                BOOLEAN NOT NULL DEFAULT false,
    is_default           BOOLEAN NOT NULL DEFAULT false,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_vehicle_reg_per_customer UNIQUE (customer_id, registration_number)
);

-- Enforce at most one default vehicle per customer
CREATE UNIQUE INDEX uq_default_vehicle_per_customer
    ON public.vehicles(customer_id)
    WHERE is_default = true;

CREATE INDEX idx_vehicles_customer_id ON public.vehicles(customer_id);

CREATE TRIGGER trg_vehicles_updated_at
    BEFORE UPDATE ON public.vehicles
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

ALTER TABLE public.vehicles ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Customers can view their own vehicles"
    ON public.vehicles FOR SELECT
    USING (customer_id = auth.uid() OR public.is_admin());

CREATE POLICY "Customers can insert their own vehicles"
    ON public.vehicles FOR INSERT
    WITH CHECK (customer_id = auth.uid() OR public.is_admin());

CREATE POLICY "Customers can update their own vehicles"
    ON public.vehicles FOR UPDATE
    USING (customer_id = auth.uid() OR public.is_admin())
    WITH CHECK (customer_id = auth.uid() OR public.is_admin());

CREATE POLICY "Customers can delete their own vehicles"
    ON public.vehicles FOR DELETE
    USING (customer_id = auth.uid() OR public.is_admin());

GRANT SELECT, INSERT, UPDATE, DELETE ON public.vehicles TO authenticated;
