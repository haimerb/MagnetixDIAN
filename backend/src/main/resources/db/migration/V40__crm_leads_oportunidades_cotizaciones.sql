-- =============================================================================
-- V40: CRM - Leads, Oportunidades, Cotizaciones
-- Tablas para el módulo CRM básico (Leads, Oportunidades, Cotizaciones)
-- =============================================================================

CREATE TABLE erp_lead (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    numero VARCHAR(40) NOT NULL UNIQUE,
    cliente_id VARCHAR(80),
    cliente_nombre VARCHAR(200),
    cliente_email VARCHAR(200),
    cliente_telefono VARCHAR(50),
    cliente_direccion VARCHAR(500),
    estado VARCHAR(20) NOT NULL DEFAULT 'NUEVO',
    fuente VARCHAR(50),
    asignado_a VARCHAR(100),
    fecha_estimada_cierre DATE,
    observaciones VARCHAR(1000),
    fecha_primer_contacto DATE,
    fecha_ultimo_contacto TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120)
);

CREATE INDEX idx_erp_lead_empresa ON erp_lead(empresa_id);
CREATE INDEX idx_erp_lead_estado ON erp_lead(estado);
CREATE INDEX idx_erp_lead_cliente ON erp_lead(cliente_id);

CREATE TABLE erp_oportunidad (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    numero VARCHAR(40) NOT NULL UNIQUE,
    lead_id BIGINT REFERENCES erp_lead(id),
    cliente_id VARCHAR(80),
    cliente_nombre VARCHAR(200),
    nombre VARCHAR(200) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTA',
    fecha_estimada_cierre DATE,
    valor_estimado NUMERIC(18,2) NOT NULL DEFAULT 0,
    probabilidad NUMERIC(5,2) NOT NULL DEFAULT 0,
    etapa VARCHAR(50),
    producto_interes VARCHAR(500),
    asignado_a VARCHAR(100),
    fecha_cierre_real DATE,
    motivo_perdida VARCHAR(500),
    observaciones VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120)
);

CREATE INDEX idx_erp_oportunidad_empresa ON erp_oportunidad(empresa_id);
CREATE INDEX idx_erp_oportunidad_lead ON erp_oportunidad(lead_id);
CREATE INDEX idx_erp_oportunidad_estado ON erp_oportunidad(estado);
CREATE INDEX idx_erp_oportunidad_fecha_cierre ON erp_oportunidad(fecha_estimada_cierre);
CREATE INDEX idx_erp_oportunidad_cliente ON erp_oportunidad(cliente_id);
CREATE INDEX idx_erp_oportunidad_asignado ON erp_oportunidad(asignado_a);

CREATE TABLE erp_cotizacion (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL,
    numero VARCHAR(40) NOT NULL UNIQUE,
    oportunidad_id BIGINT REFERENCES erp_oportunidad(id),
    cliente_id VARCHAR(80),
    cliente_nombre VARCHAR(200),
    fecha DATE NOT NULL,
    fecha_vencimiento DATE NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR',
    subtotal NUMERIC(18,2) NOT NULL DEFAULT 0,
    impuestos NUMERIC(18,2) NOT NULL DEFAULT 0,
    total NUMERIC(18,2) NOT NULL DEFAULT 0,
    moneda VARCHAR(10) NOT NULL DEFAULT 'COP',
    asignado_a VARCHAR(100),
    observaciones VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120)
);

CREATE INDEX idx_erp_cotizacion_empresa ON erp_cotizacion(empresa_id);
CREATE INDEX idx_erp_cotizacion_oportunidad ON erp_cotizacion(oportunidad_id);
CREATE INDEX idx_erp_cotizacion_estado ON erp_cotizacion(estado);
CREATE INDEX idx_erp_cotizacion_fecha_vencimiento ON erp_cotizacion(fecha_vencimiento);
CREATE INDEX idx_erp_cotizacion_cliente ON erp_cotizacion(cliente_id);

CREATE TABLE erp_cotizacion_linea (
    id BIGSERIAL PRIMARY KEY,
    cotizacion_id BIGINT NOT NULL REFERENCES erp_cotizacion(id) ON DELETE CASCADE,
    numero_linea INT NOT NULL,
    producto_id VARCHAR(80),
    producto_nombre VARCHAR(300) NOT NULL,
    descripcion VARCHAR(1000),
    cantidad NUMERIC(18,4) NOT NULL DEFAULT 0,
    precio_unitario NUMERIC(18,4) NOT NULL DEFAULT 0,
    descuento_porcentaje NUMERIC(5,2) NOT NULL DEFAULT 0,
    impuesto_codigo VARCHAR(20),
    subtotal NUMERIC(18,2) NOT NULL DEFAULT 0,
    impuestos NUMERIC(18,2) NOT NULL DEFAULT 0,
    total NUMERIC(18,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(120),
    updated_by VARCHAR(120)
);

CREATE INDEX idx_erp_cotizacion_linea_cotizacion ON erp_cotizacion_linea(cotizacion_id);