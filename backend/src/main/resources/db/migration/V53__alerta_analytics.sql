-- Tabla de alertas de analytics / KPIs
CREATE TABLE IF NOT EXISTS alerta_analytics (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    kpi_id VARCHAR(100) NOT NULL,
    kpi_nombre VARCHAR(150),
    tipo VARCHAR(50) NOT NULL, -- UMBRAL_SUPERIOR, UMBRAL_INFERIOR, VARIACION_PORCENTUAL
    umbral NUMERIC(18,2) NOT NULL,
    operador VARCHAR(20) NOT NULL, -- MAYOR_QUE, MENOR_QUE, MAYOR_IGUAL, MENOR_IGUAL
    severidad VARCHAR(20) NOT NULL, -- INFO, WARNING, CRITICAL
    mensaje VARCHAR(500),
    activa BOOLEAN NOT NULL DEFAULT true,
    destinatarios_json TEXT,
    creada_en TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ultima_activacion TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_alerta_analytics_empresa ON alerta_analytics(empresa_id);
CREATE INDEX IF NOT EXISTS idx_alerta_analytics_activa ON alerta_analytics(activa);
CREATE INDEX IF NOT EXISTS idx_alerta_analytics_kpi ON alerta_analytics(kpi_id);
CREATE INDEX IF NOT EXISTS idx_alerta_analytics_empresa_activa ON alerta_analytics(empresa_id, activa);