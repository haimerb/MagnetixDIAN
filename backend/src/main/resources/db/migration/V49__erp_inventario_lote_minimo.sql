-- =============================================================================
-- V49: ERP - Inventario Lotes y Mínimos
-- Tablas para lotes/series de inventario y stock mínimos
-- =============================================================================

CREATE TABLE erp_inventario_lote (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    producto_id VARCHAR(80) NOT NULL,
    numero_lote VARCHAR(100) NOT NULL,
    fecha_vencimiento DATE,
    fecha_fabricacion DATE,
    cantidad NUMERIC(18,4) NOT NULL DEFAULT 0,
    costo_unitario NUMERIC(18,4) NOT NULL DEFAULT 0,
    bodega VARCHAR(80),
    estado VARCHAR(20) NOT NULL DEFAULT 'DISPONIBLE',
    observaciones VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120)
);

CREATE INDEX idx_erp_inventario_lote_empresa ON erp_inventario_lote(empresa_id);
CREATE INDEX idx_erp_inventario_lote_producto ON erp_inventario_lote(producto_id);
CREATE INDEX idx_erp_inventario_lote_bodega ON erp_inventario_lote(bodega);
CREATE INDEX idx_erp_inventario_lote_fecha_vencimiento ON erp_inventario_lote(fecha_vencimiento);
CREATE INDEX idx_erp_inventario_lote_numero ON erp_inventario_lote(numero_lote);

CREATE TABLE erp_inventario_minimo (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    producto_id VARCHAR(80) NOT NULL,
    bodega VARCHAR(80) NOT NULL,
    stock_minimo NUMERIC(18,4) NOT NULL DEFAULT 0,
    stock_maximo NUMERIC(18,4),
    punto_reorden NUMERIC(18,4),
    proveedor_preferido_id VARCHAR(80),
    dias_entrega INTEGER,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120),
    UNIQUE (empresa_id, producto_id, bodega)
);

CREATE INDEX idx_erp_inventario_minimo_empresa ON erp_inventario_minimo(empresa_id);
CREATE INDEX idx_erp_inventario_minimo_bodega ON erp_inventario_minimo(bodega);
CREATE INDEX idx_erp_inventario_minimo_producto ON erp_inventario_minimo(producto_id);