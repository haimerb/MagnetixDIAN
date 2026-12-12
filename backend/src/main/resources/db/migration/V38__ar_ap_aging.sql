ALTER TABLE factura
    ADD COLUMN saldo_pendiente NUMERIC(18,2),
    ADD COLUMN factura_pagada BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN pago_id BIGINT;

CREATE TABLE factura_por_pagar (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    proveedor_id VARCHAR(80),
    proveedor_nombre VARCHAR(200),
    numero VARCHAR(80) NOT NULL,
    numero_documento VARCHAR(80),
    documento_radian_id BIGINT REFERENCES documento_radian(id),
    fecha_emision DATE NOT NULL,
    fecha_vencimiento DATE,
    moneda VARCHAR(3) NOT NULL DEFAULT 'COP',
    total NUMERIC(18,2) NOT NULL,
    saldo_pendiente NUMERIC(18,2) NOT NULL,
    factura_pagada BOOLEAN NOT NULL DEFAULT FALSE,
    pago_id BIGINT,
    estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTA',
    observaciones VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE pago_factura (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    factura_id BIGINT NOT NULL REFERENCES factura(id) ON DELETE CASCADE,
    pago_id BIGINT,
    fecha DATE NOT NULL,
    valor NUMERIC(18,2) NOT NULL,
    referencia VARCHAR(120),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE pago_factura_por_pagar (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    factura_por_pagar_id BIGINT NOT NULL REFERENCES factura_por_pagar(id) ON DELETE CASCADE,
    pago_id BIGINT,
    fecha DATE NOT NULL,
    valor NUMERIC(18,2) NOT NULL,
    referencia VARCHAR(120),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE erp_cobro_cliente
    ADD COLUMN factura_id BIGINT REFERENCES factura(id);

ALTER TABLE erp_pago_proveedor
    ADD COLUMN factura_pagar_id BIGINT REFERENCES factura_por_pagar(id);

CREATE INDEX idx_pago_factura_factura ON pago_factura(factura_id);
CREATE INDEX idx_pago_factura_por_pagar_factura ON pago_factura_por_pagar(factura_por_pagar_id);
CREATE INDEX idx_factura_por_pagar_empresa ON factura_por_pagar(empresa_id);
CREATE INDEX idx_erp_cobro_cliente_factura ON erp_cobro_cliente(factura_id);
CREATE INDEX idx_erp_pago_proveedor_factura_pagar ON erp_pago_proveedor(factura_pagar_id);
