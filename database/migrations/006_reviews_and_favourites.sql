-- ============================================================================
-- SmartPark - Reviews, Ratings & Favourites Migration
-- Migration: 006_reviews_and_favourites.sql
-- ============================================================================

CREATE TABLE public.reviews (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    facility_id        UUID NOT NULL REFERENCES public.parking_facilities(id) ON DELETE CASCADE,
    customer_id        UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    reservation_id     UUID NOT NULL UNIQUE REFERENCES public.reservations(id) ON DELETE RESTRICT,
    rating             SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment            TEXT,
    owner_reply        TEXT,
    owner_replied_at   TIMESTAMPTZ,
    is_hidden          BOOLEAN NOT NULL DEFAULT false,
    moderation_reason  TEXT,
    moderated_by       UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    moderated_at       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_reviews_facility_id ON public.reviews(facility_id);
CREATE INDEX idx_reviews_customer_id ON public.reviews(customer_id);
CREATE INDEX idx_reviews_is_hidden ON public.reviews(is_hidden);

CREATE TRIGGER trg_reviews_updated_at
    BEFORE UPDATE ON public.reviews
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

CREATE TABLE public.favourites (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id  UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    facility_id  UUID NOT NULL REFERENCES public.parking_facilities(id) ON DELETE CASCADE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_favourite_customer_facility UNIQUE (customer_id, facility_id)
);

CREATE INDEX idx_favourites_customer_id ON public.favourites(customer_id);

ALTER TABLE public.reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.favourites ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Public views visible reviews; customers and admins view own/all"
    ON public.reviews FOR SELECT
    USING (is_hidden = false OR customer_id = auth.uid() OR public.is_admin());

CREATE POLICY "Customers manage own reviews"
    ON public.reviews FOR INSERT
    WITH CHECK (customer_id = auth.uid());

CREATE POLICY "Customers update own reviews; admins moderate any"
    ON public.reviews FOR UPDATE
    USING (customer_id = auth.uid() OR public.is_admin())
    WITH CHECK (customer_id = auth.uid() OR public.is_admin());

CREATE POLICY "Customers delete own reviews"
    ON public.reviews FOR DELETE
    USING (customer_id = auth.uid() OR public.is_admin());

CREATE POLICY "Customers manage own favourites"
    ON public.favourites FOR ALL
    USING (customer_id = auth.uid())
    WITH CHECK (customer_id = auth.uid());

GRANT SELECT, INSERT, UPDATE, DELETE ON public.reviews TO authenticated;
GRANT SELECT ON public.reviews TO anon;
GRANT SELECT, INSERT, DELETE ON public.favourites TO authenticated;
