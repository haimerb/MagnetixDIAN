-- =============================================================================
-- V47: Force erp_bodega table creation for e2e
-- Force creation of erp_bodega table with all required columns for e2e
-- =============================================================================

-- Drop and recreate if exists with wrong schema, or create if not exists
DO $$
BEGIN
    -- Check if table exists
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'erp_bodega') THEN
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
    ELSE
        -- Add missing columns if they don't exist
        IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'erp_bodega' AND column_name = 'created_at') THEN
            ALTER TABLE erp_bodega ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
        END IF;
        IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'erp_bodega' AND column_name = 'updated_at') THEN
            ALTER TABLE erp_bodega ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
        END IF;
        IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'erp_bodega' AND column_name = 'created_by') THEN
            ALTER TABLE erp_bodega ADD COLUMN created_by VARCHAR(120);
        END IF;
        IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'erp_bodega' AND column_name = 'updated_by') THEN
            ALTER TABLE erp_bodega ADD COLUMN updated_by VARCHAR(120);
        END IF;
        IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'erp_bodega' AND column_name = 'activa') THEN
            ALTER TABLE erp_bodega ADD COLUMN activa BOOLEAN NOT NULL DEFAULT TRUE;
        END IF;
        IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'erp_bodega' AND column_name = 'es_principal') THEN
            ALTER TABLE erp_bodega ADD COLUMN es_principal BOOLEAN NOT NULL DEFAULT FALSE;
        END IF;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_erp_bodega_empresa ON erp_bodega(empresa_id);
CREATE INDEX IF NOT EXISTS idx_erp_bodega_codigo ON erp_bodega(codigo);
CREATE INDEX IF NOT EXISTS idx_erp_bodega_activa ON erp_bodega(activa);