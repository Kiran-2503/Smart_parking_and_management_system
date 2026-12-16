-- ============================================================================
-- SmartPark - EV Charging & Accessibility Metadata Migration
-- Migration: 007_ev_and_accessibility.sql
-- ============================================================================

ALTER TABLE public.parking_slots
    ADD COLUMN IF NOT EXISTS has_ev_charger          BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS charger_connector_type  TEXT CHECK (
        charger_connector_type IS NULL
        OR charger_connector_type IN ('TYPE_2', 'CCS2', 'CHADEMO', 'GB_T', 'BHARAT_AC001', 'BHARAT_DC001')
    ),
    ADD COLUMN IF NOT EXISTS charging_power_kw       NUMERIC(6, 2) CHECK (
        charging_power_kw IS NULL OR charging_power_kw > 0
    ),
    ADD COLUMN IF NOT EXISTS charging_rate_per_kwh   NUMERIC(8, 2) CHECK (
        charging_rate_per_kwh IS NULL OR charging_rate_per_kwh >= 0
    ),
    ADD COLUMN IF NOT EXISTS charger_status          TEXT CHECK (
        charger_status IS NULL
        OR charger_status IN ('OPERATIONAL', 'OFFLINE', 'MAINTENANCE')
    ),
    ADD COLUMN IF NOT EXISTS is_accessible           BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS accessibility_notes     TEXT;

CREATE INDEX IF NOT EXISTS idx_parking_slots_ev
    ON public.parking_slots(has_ev_charger, charger_connector_type, charging_power_kw)
    WHERE has_ev_charger = true;

CREATE INDEX IF NOT EXISTS idx_parking_slots_accessible
    ON public.parking_slots(is_accessible)
    WHERE is_accessible = true;
