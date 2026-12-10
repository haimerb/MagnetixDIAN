-- =============================================================================
-- V44: Compras - Requisiciones, 3-way match y campos de auditoría
-- Tablas para el módulo Compras completo con Requisiciones y 3-way match
-- =============================================================================

-- Requisiciones
CREATE TABLE erp_requisicion (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    numero VARCHAR(40) NOT NULL UNIQUE,
    solicitante_id VARCHAR(100),
    solicitante_nombre VARCHAR(200),
    centro_costo_id BIGINT,
    fecha DATE NOT NULL,
    fecha_requerida DATE,
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR',
    aprobado_por VARCHAR(100),
    fecha_aprobacion DATE,
    motivo_rechazo VARCHAR(500),
    observaciones VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120)
);

CREATE INDEX idx_erp_requisicion_empresa ON erp_requisicion(empresa_id);
CREATE INDEX idx_erp_requisicion_estado ON erp_requisicion(estado);
CREATE INDEX idx_erp_requisicion_solicitante ON erp_requisicion(solicitante_id);

CREATE TABLE erp_requisicion_linea (
    id BIGSERIAL PRIMARY KEY,
    requisicion_id BIGINT NOT NULL REFERENCES erp_requisicion(id) ON DELETE CASCADE,
    numero_linea INT NOT NULL,
    producto_id VARCHAR(80),
    producto_nombre VARCHAR(300) NOT NULL,
    descripcion VARCHAR(1000),
    cantidad NUMERIC(18,4) NOT NULL DEFAULT 0,
    precio_referencia NUMERIC(18,4) NOT NULL DEFAULT 0,
    impuesto_codigo VARCHAR(20)
);

CREATE INDEX idx_erp_requisicion_linea_requisicion ON erp_requisicion_linea(requisicion_id);

-- Actualizar erp_compra: agregar campos de 3-way match y requisición
ALTER TABLE erp_compra
    ADD COLUMN IF NOT EXISTS requisicion_id BIGINT,
    ADD COLUMN IF NOT EXISTS estado_match VARCHAR(20) NOT NULL DEFAULT 'SIN_FACTURA',
    ADD COLUMN IF NOT EXISTS factura_id BIGINT,
    ADD COLUMN IF NOT EXISTS recepcion_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_erp_compra_requisicion ON erp_compra(requisicion_id);
CREATE INDEX IF NOT EXISTS idx_erp_compra_estado_match ON erp_compra(estado_match);

-- Actualizar erp_recepcion: agregar campos de 3-way match
ALTER TABLE erp_recepcion
    ADD COLUMN IF NOT EXISTS estado_match VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    ADD COLUMN IF NOT EXISTS factura_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_erp_recepcion_estado_match ON erp_recepcion(estado_match);

-- Asegurar columnas de auditoría en erp_requisicion (si no existen)
ALTER TABLE erp_requisicion
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(120),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(120);

ALTER TABLE erp_requisicion_linea
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(120),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(120);