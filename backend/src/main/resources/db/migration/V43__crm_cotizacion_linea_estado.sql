-- =============================================================================
-- V43: Add estado column to erp_cotizacion_linea
-- Required for ErpBaseJpa schema validation in e2e
-- =============================================================================

ALTER TABLE erp_cotizacion_linea
    ADD COLUMN IF NOT EXISTS estado VARCHAR(30) NOT NULL DEFAULT 'ACTIVO';