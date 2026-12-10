-- =============================================================================
-- V45: ERP - Bodegas
-- Tabla para gestión de bodegas/almacenes
-- =============================================================================

CREATE TABLE erp_bodega (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    direccion VARCHAR(200),
    responsable_id VARCHAR(100),
    responsable_nombre VARCHAR(200),
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    es_principal BOOLEAN NOT NULL DEFAULT FALSE,
    observaciones VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120)
);

CREATE INDEX idx_erp_bodega_empresa ON erp_bodega(empresa_id);
CREATE INDEX idx_erp_bodega_codigo ON erp_bodega(codigo);
CREATE INDEX idx_erp_bodega_activa ON erp_bodega(activa);