-- =============================================================================
-- V42: Add empresa_id to erp_cotizacion_linea
-- Required for ErpBaseJpa schema validation in e2e
-- =============================================================================

ALTER TABLE erp_cotizacion_linea
    ADD COLUMN IF NOT EXISTS empresa_id BIGINT NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_erp_cotizacion_linea_empresa ON erp_cotizacion_linea(empresa_id);