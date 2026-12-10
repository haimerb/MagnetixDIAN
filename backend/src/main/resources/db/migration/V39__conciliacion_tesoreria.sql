-- =============================================================================
-- V39: Conciliación de tesorería
-- Tablas para persistir resultados de conciliación bancaria (libro vs extracto)
-- =============================================================================

CREATE TABLE conciliacion_tesoreria (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    fecha_desde DATE,
    fecha_hasta DATE,
    saldo_libro NUMERIC(18,2) NOT NULL DEFAULT 0,
    saldo_banco NUMERIC(18,2) NOT NULL DEFAULT 0,
    diferencia NUMERIC(18,2) NOT NULL DEFAULT 0,
    coincidencias INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_conciliacion_tesoreria_empresa ON conciliacion_tesoreria(empresa_id);

CREATE TABLE conciliacion_tesoreria_linea (
    id BIGSERIAL PRIMARY KEY,
    conciliacion_id BIGINT NOT NULL REFERENCES conciliacion_tesoreria(id) ON DELETE CASCADE,
    fecha DATE,
    referencia VARCHAR(120),
    cuenta_codigo VARCHAR(20),
    descripcion VARCHAR(300),
    valor_libro NUMERIC(18,2) NOT NULL DEFAULT 0,
    valor_banco NUMERIC(18,2) NOT NULL DEFAULT 0,
    estado VARCHAR(20) NOT NULL
);

CREATE INDEX idx_conciliacion_tesoreria_linea_conciliacion ON conciliacion_tesoreria_linea(conciliacion_id);