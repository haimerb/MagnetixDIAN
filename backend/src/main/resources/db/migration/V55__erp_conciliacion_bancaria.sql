-- Tablas del módulo ERP (conciliación bancaria y movimientos recurrentes)
-- que existían solo en BDs históricas (creadas fuera de Flyway).
-- Entidades: ErpConciliacionBancariaJpa, ErpConciliacionLineaJpa, ErpMovimientoRecurrenteJpa

CREATE TABLE IF NOT EXISTS erp_conciliacion_bancaria (
    id                BIGSERIAL PRIMARY KEY,
    empresa_id        BIGINT        NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    cuenta_bancaria_id BIGINT       NOT NULL,
    fecha             DATE          NOT NULL,
    saldo_banco       NUMERIC(18,2) NOT NULL,
    saldo_libro       NUMERIC(18,2) NOT NULL,
    diferencia        NUMERIC(18,2) NOT NULL,
    estado            VARCHAR(20)   DEFAULT 'PENDIENTE',
    observaciones     VARCHAR(1000),
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by        VARCHAR(120),
    updated_by        VARCHAR(120)
);

CREATE INDEX IF NOT EXISTS idx_erp_conciliacion_cuenta ON erp_conciliacion_bancaria(cuenta_bancaria_id);
CREATE INDEX IF NOT EXISTS idx_erp_conciliacion_fecha ON erp_conciliacion_bancaria(fecha);
CREATE INDEX IF NOT EXISTS idx_erp_conciliacion_estado ON erp_conciliacion_bancaria(estado);

CREATE TABLE IF NOT EXISTS erp_conciliacion_linea (
    id                     BIGSERIAL PRIMARY KEY,
    conciliacion_id        BIGINT        NOT NULL REFERENCES erp_conciliacion_bancaria(id) ON DELETE CASCADE,
    movimiento_tesoreria_id BIGINT,
    movimiento_banco_id    BIGINT,
    fecha                  DATE          NOT NULL,
    referencia             VARCHAR(120),
    valor_banco            NUMERIC(18,2),
    valor_libro            NUMERIC(18,2),
    diferencia             NUMERIC(18,2),
    estado                 VARCHAR(20),
    descripcion            VARCHAR(500),
    created_at             TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_erp_conciliacion_linea_conciliacion ON erp_conciliacion_linea(conciliacion_id);
CREATE INDEX IF NOT EXISTS idx_erp_conciliacion_linea_movimiento ON erp_conciliacion_linea(movimiento_tesoreria_id);
CREATE INDEX IF NOT EXISTS idx_erp_conciliacion_linea_estado ON erp_conciliacion_linea(estado);

CREATE TABLE IF NOT EXISTS erp_movimiento_recurrente (
    id               BIGSERIAL PRIMARY KEY,
    empresa_id       BIGINT        NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    cuenta_bancaria_id BIGINT      NOT NULL,
    tipo             VARCHAR(30)   NOT NULL,
    fecha_proxima    DATE          NOT NULL,
    fecha_fin        DATE          NOT NULL,
    frecuencia_dias  INTEGER       NOT NULL,
    valor            NUMERIC(18,2) NOT NULL,
    tipo_movimiento  VARCHAR(20),
    descripcion      VARCHAR(300),
    referencia_tipo  VARCHAR(40),
    referencia_id    VARCHAR(80),
    activo           BOOLEAN       NOT NULL DEFAULT true,
    ultima_ejecucion DATE,
    veces_ejecutado  INTEGER,
    max_ejecuciones  INTEGER,
    estado           VARCHAR(30)   NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(120),
    updated_by       VARCHAR(120)
);

CREATE INDEX IF NOT EXISTS idx_erp_mov_recurrente_cuenta ON erp_movimiento_recurrente(cuenta_bancaria_id);
CREATE INDEX IF NOT EXISTS idx_erp_mov_recurrente_fecha_prox ON erp_movimiento_recurrente(fecha_proxima);
CREATE INDEX IF NOT EXISTS idx_erp_mov_recurrente_activo ON erp_movimiento_recurrente(activo);
