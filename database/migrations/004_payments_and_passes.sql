-- ============================================================================
-- SmartPark - Payments & Digital Parking Passes Migration
-- Migration: 004_payments_and_passes.sql
-- ============================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'payment_status') THEN
        CREATE TYPE public.payment_status AS ENUM (
            'PENDING',
            'PAID',
            'FAILED',
            'REFUNDED',
            'NOT_REQUIRED'
        );
    END IF;
END
$$;

CREATE TABLE public.payments (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reservation_id       UUID NOT NULL REFERENCES public.reservations(id) ON DELETE RESTRICT,
    customer_id          UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    facility_id          UUID NOT NULL REFERENCES public.parking_facilities(id) ON DELETE RESTRICT,
    amount_inr           NUMERIC(10, 2) NOT NULL CHECK (amount_inr >= 0),
    currency             TEXT NOT NULL DEFAULT 'INR',
    provider             TEXT NOT NULL DEFAULT 'RAZORPAY_SANDBOX',
    provider_order_id    TEXT UNIQUE,
    provider_payment_id  TEXT UNIQUE,
    payment_method       TEXT,
    status               public.payment_status NOT NULL DEFAULT 'PENDING',
    receipt_number       TEXT UNIQUE,
    failure_reason       TEXT,
    paid_at              TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_payments_reservation_id ON public.payments(reservation_id);
CREATE INDEX idx_payments_customer_id ON public.payments(customer_id);
CREATE INDEX idx_payments_facility_id ON public.payments(facility_id);
CREATE INDEX idx_payments_status ON public.payments(status);

CREATE TRIGGER trg_payments_updated_at
    BEFORE UPDATE ON public.payments
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

CREATE TABLE public.qr_tokens (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reservation_id  UUID NOT NULL UNIQUE REFERENCES public.reservations(id) ON DELETE CASCADE,
    customer_id     UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    token_hash      TEXT NOT NULL UNIQUE,
    pass_code       TEXT NOT NULL UNIQUE,
    is_consumed     BOOLEAN NOT NULL DEFAULT false,
    consumed_at     TIMESTAMPTZ,
    expires_at      TIMESTAMPTZ NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_qr_tokens_customer_id ON public.qr_tokens(customer_id);

ALTER TABLE public.payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.qr_tokens ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Customers view own payments; owners view facility payments"
    ON public.payments FOR SELECT
    USING (
        customer_id = auth.uid()
        OR public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_facilities pf
            WHERE pf.id = payments.facility_id
              AND pf.owner_id = auth.uid()
        )
    );

CREATE POLICY "Customers view own qr_tokens"
    ON public.qr_tokens FOR SELECT
    USING (customer_id = auth.uid() OR public.is_admin());

GRANT SELECT, INSERT, UPDATE ON public.payments TO authenticated;
GRANT SELECT, INSERT, UPDATE ON public.qr_tokens TO authenticated;
