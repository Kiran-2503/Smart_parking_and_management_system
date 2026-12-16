-- ============================================================================
-- SmartPark - In-App Notifications Migration
-- Migration: 008_notifications.sql
-- ============================================================================

CREATE TABLE public.notifications (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    category    TEXT NOT NULL CHECK (
                    category IN ('RESERVATION', 'PAYMENT', 'FACILITY', 'REVIEW', 'SYSTEM')
                ),
    title       TEXT NOT NULL,
    message     TEXT NOT NULL,
    target_url  TEXT,
    dedupe_key  TEXT,
    is_read     BOOLEAN NOT NULL DEFAULT false,
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user_unread
    ON public.notifications(user_id, is_read, created_at DESC);

CREATE UNIQUE INDEX uq_notifications_user_dedupe
    ON public.notifications(user_id, dedupe_key)
    WHERE dedupe_key IS NOT NULL;

ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users manage their own notifications"
    ON public.notifications FOR ALL
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

GRANT SELECT, INSERT, UPDATE, DELETE ON public.notifications TO authenticated;
