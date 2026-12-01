-- =============================================================================
-- V35: Missing FK indexes across core and ERP tables
-- Adds indexes on foreign key columns that were created without indexes.
-- Plain CREATE INDEX (not CONCURRENTLY) so it runs inside Flyway's transaction.
-- =============================================================================

-- Core: medio_magnetico.usuario_creador (FK to usuario)
CREATE INDEX IF NOT EXISTS idx_medio_magnetico_usuario_creador
    ON medio_magnetico(usuario_creador);

-- Core: validacion.medio_magnetico_id (FK to medio_magnetico)
CREATE INDEX IF NOT EXISTS idx_validacion_medio_magnetico
    ON validacion(medio_magnetico_id);

-- Core: notificacion.medio_magnetico_id (FK to medio_magnetico)
CREATE INDEX IF NOT EXISTS idx_notificacion_medio_magnetico
    ON notificacion(medio_magnetico_id);

-- Facturación: factura.usuario_creador (FK to usuario)
CREATE INDEX IF NOT EXISTS idx_factura_usuario_creador
    ON factura(usuario_creador);

-- Contabilidad: asiento_contable_linea.cuenta_contable_id (FK to cuenta_contable)
CREATE INDEX IF NOT EXISTS idx_asiento_linea_cuenta_contable
    ON asiento_contable_linea(cuenta_contable_id);

-- ERP V28: erp_pedido.orden_venta_id (FK to erp_orden_venta)
CREATE INDEX IF NOT EXISTS idx_erp_pedido_orden_venta
    ON erp_pedido(orden_venta_id);

-- ERP V28: erp_recepcion.compra_id (FK to erp_compra)
CREATE INDEX IF NOT EXISTS idx_erp_recepcion_compra
    ON erp_recepcion(compra_id);

-- ERP V28: erp_depreciacion.activo_id (FK to erp_activo)
CREATE INDEX IF NOT EXISTS idx_erp_depreciacion_activo
    ON erp_depreciacion(activo_id);

-- ERP V28: erp_movimiento_tesoreria.cuenta_bancaria_id (FK to erp_cuenta_bancaria)
CREATE INDEX IF NOT EXISTS idx_erp_tesoreria_cuenta_bancaria
    ON erp_movimiento_tesoreria(cuenta_bancaria_id);

-- ERP V28: erp_pago_proveedor.compra_id (FK to erp_compra)
CREATE INDEX IF NOT EXISTS idx_erp_pago_proveedor_compra
    ON erp_pago_proveedor(compra_id);

-- ERP V28: erp_pago_proveedor.cuenta_bancaria_id (FK to erp_cuenta_bancaria)
CREATE INDEX IF NOT EXISTS idx_erp_pago_proveedor_cuenta_bancaria
    ON erp_pago_proveedor(cuenta_bancaria_id);

-- ERP V28: erp_cobro_cliente.pedido_id (FK to erp_pedido)
CREATE INDEX IF NOT EXISTS idx_erp_cobro_cliente_pedido
    ON erp_cobro_cliente(pedido_id);

-- ERP V28: erp_cobro_cliente.cuenta_bancaria_id (FK to erp_cuenta_bancaria)
CREATE INDEX IF NOT EXISTS idx_erp_cobro_cliente_cuenta_bancaria
    ON erp_cobro_cliente(cuenta_bancaria_id);

-- Conciliación: lookup by documento RADIAN / asiento contable
CREATE INDEX IF NOT EXISTS idx_conciliacion_linea_documento_radian
    ON conciliacion_linea(documento_radian_id);

CREATE INDEX IF NOT EXISTS idx_conciliacion_linea_asiento_contable
    ON conciliacion_linea(asiento_contable_id);

-- Documento → asiento: lookup by documento RADIAN / asiento contable
CREATE INDEX IF NOT EXISTS idx_documento_asiento_documento_radian
    ON documento_asiento(documento_radian_id);

CREATE INDEX IF NOT EXISTS idx_documento_asiento_asiento_contable
    ON documento_asiento(asiento_contable_id);