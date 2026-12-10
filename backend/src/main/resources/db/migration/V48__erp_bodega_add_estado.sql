-- =============================================================================
-- V48: Add estado column to erp_bodega
-- Add missing estado column required by ErpBaseJpa
-- =============================================================================

ALTER TABLE erp_bodega
    ADD COLUMN IF NOT EXISTS estado VARCHAR(30) NOT NULL DEFAULT 'ACTIVA';