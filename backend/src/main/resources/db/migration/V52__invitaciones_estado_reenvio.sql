-- Invitaciones: agregar ID, estado, soporte para reenvío y cancelación

-- Agregar columna ID serial
ALTER TABLE invitacion_tenant ADD COLUMN IF NOT EXISTS id BIGSERIAL;
ALTER TABLE invitacion_tenant ALTER COLUMN id SET NOT NULL;

-- Agregar columna estado
ALTER TABLE invitacion_tenant ADD COLUMN IF NOT EXISTS estado VARCHAR(30) NOT NULL DEFAULT 'PENDING';

-- Agregar columna actualizado_en
ALTER TABLE invitacion_tenant ADD COLUMN IF NOT EXISTS actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now();

-- Actualizar PK para usar id en lugar de token_hash (token_hash sigue siendo único)
ALTER TABLE invitacion_tenant DROP CONSTRAINT IF EXISTS invitacion_tenant_pkey;
ALTER TABLE invitacion_tenant ADD PRIMARY KEY (id);

-- Índices adicionales
CREATE INDEX IF NOT EXISTS idx_invitacion_tenant_token_hash ON invitacion_tenant(token_hash);
CREATE INDEX IF NOT EXISTS idx_invitacion_tenant_estado ON invitacion_tenant(estado);

-- Comentarios
COMMENT ON TABLE invitacion_tenant IS 'Invitaciones de usuarios a empresas (multi-empresa)';
COMMENT ON COLUMN invitacion_tenant.estado IS 'PENDING, ACCEPTED, EXPIRED, CANCELLED';
