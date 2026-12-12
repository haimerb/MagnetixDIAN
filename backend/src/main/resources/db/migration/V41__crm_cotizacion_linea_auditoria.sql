-- =============================================================================
-- V41: Add audit columns to erp_cotizacion_linea
-- Adds created_at, updated_at, created_by, updated_by columns required by ErpBaseJpa
-- =============================================================================

ALTER TABLE erp_cotizacion_linea
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(120),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(120);