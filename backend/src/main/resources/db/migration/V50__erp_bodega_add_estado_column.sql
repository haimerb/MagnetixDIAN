-- =============================================================================
-- V48: Add estado column to erp_bodega
-- Required for ErpBaseJpa schema validation in e2e
-- =============================================================================

ALTER TABLE erp_bodega
    ADD COLUMN IF NOT EXISTS estado VARCHAR(30) NOT NULL DEFAULT 'ACTIVO';