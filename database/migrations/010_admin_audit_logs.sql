-- ============================================================================
-- SmartPark - Admin Audit Logs Migration
-- Migration: 010_admin_audit_logs.sql
-- ============================================================================

CREATE TABLE public.admin_audit_logs (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id     UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    action       TEXT NOT NULL,
    target_type  TEXT NOT NULL,
    target_id    UUID NOT NULL,
    details      TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_admin_audit_logs_created_at ON public.admin_audit_logs(created_at DESC);
CREATE INDEX idx_admin_audit_logs_admin_id ON public.admin_audit_logs(admin_id);

ALTER TABLE public.admin_audit_logs ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Admins can view and insert audit logs"
    ON public.admin_audit_logs FOR ALL
    USING (public.is_admin())
    WITH CHECK (public.is_admin());

GRANT SELECT, INSERT ON public.admin_audit_logs TO authenticated;
