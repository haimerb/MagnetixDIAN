-- Multi-empresa: permitir que un usuario pertenezca a múltiples empresas
-- Mantener empresa_id en usuario para compatibilidad (empresa principal)

CREATE TABLE IF NOT EXISTS usuario_empresas (
    usuario_id BIGINT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    empresa_id BIGINT NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    es_principal BOOLEAN NOT NULL DEFAULT FALSE,
    rol_empresa VARCHAR(50) NOT NULL DEFAULT 'USUARIO',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (usuario_id, empresa_id)
);

CREATE INDEX IF NOT EXISTS idx_usuario_empresas_empresa ON usuario_empresas(empresa_id);
CREATE INDEX IF NOT EXISTS idx_usuario_empresas_principal ON usuario_empresas(usuario_id) WHERE es_principal;

-- Migrar datos existentes: poblar usuario_empresas desde usuario.empresa_id
INSERT INTO usuario_empresas (usuario_id, empresa_id, es_principal, rol_empresa)
SELECT u.id, u.empresa_id, TRUE, 'USUARIO'
FROM usuario u
WHERE u.empresa_id IS NOT NULL
ON CONFLICT (usuario_id, empresa_id) DO NOTHING;

-- Agregar columna empresa_actual_id al JWT/claims para contexto de empresa activa
-- (se maneja en el token, no en BD)

-- Tabla de configuración por empresa (settings por tenant)
CREATE TABLE IF NOT EXISTS empresa_config (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresa(id) ON DELETE CASCADE,
    clave VARCHAR(100) NOT NULL,
    valor TEXT,
    tipo VARCHAR(20) NOT NULL DEFAULT 'STRING', -- STRING, NUMBER, BOOLEAN, JSON
    descripcion VARCHAR(300),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (empresa_id, clave)
);

CREATE INDEX IF NOT EXISTS idx_empresa_config_empresa ON empresa_config(empresa_id);

-- Configuraciones por defecto para la empresa demo (id=1)
INSERT INTO empresa_config (empresa_id, clave, valor, tipo, descripcion) VALUES
(1, 'moneda_base', 'COP', 'STRING', 'Moneda base de la empresa'),
(1, 'zona_horaria', 'America/Bogota', 'STRING', 'Zona horaria para reportes'),
(1, 'formato_fecha', 'dd/MM/yyyy', 'STRING', 'Formato de fecha para UI'),
(1, 'decimales_moneda', '2', 'NUMBER', 'Decimales para montos'),
(1, 'iva_porcentaje', '19', 'NUMBER', 'Porcentaje IVA general'),
(1, 'retencion_ica_porcentaje', '0.00414', 'NUMBER', 'Porcentaje retención ICA'),
(1, 'retencion_fuente_porcentaje', '0.015', 'NUMBER', 'Porcentaje retención fuente'),
(1, 'dias_vencimiento_factura', '30', 'NUMBER', 'Días por defecto para vencimiento facturas'),
(1, 'requiere_aprobacion_factura', 'false', 'BOOLEAN', 'Requiere aprobación antes de emitir factura'),
(1, 'permite_factura_manual', 'true', 'BOOLEAN', 'Permite crear facturas manualmente'),
(1, 'logo_url', '', 'STRING', 'URL del logo de la empresa'),
(1, 'color_primario', '#1976d2', 'STRING', 'Color primario branding'),
(1, 'color_secundario', '#dc004e', 'STRING', 'Color secundario branding')
ON CONFLICT (empresa_id, clave) DO NOTHING;

-- Actualizar usuario admin para tener acceso a todas las empresas (rol ADMIN global)
-- El rol ADMIN ya permite acceso a cualquier empresa via AutorizacionEmpresa