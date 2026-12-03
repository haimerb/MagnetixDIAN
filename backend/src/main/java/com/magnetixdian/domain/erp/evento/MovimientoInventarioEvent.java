package com.magnetixdian.domain.erp.evento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record MovimientoInventarioEvent(
        Long empresaId,
        Long movimientoId,
        String tipoMovimiento,
        String bodega,
        String productoId,
        String descripcion,
        BigDecimal cantidad,
        BigDecimal costoUnitario,
        BigDecimal valor,
        LocalDate fecha,
        String referenciaTipo,
        String referenciaId,
        OffsetDateTime ocurridoEn) implements EventoDominioErp {
    @Override
    public String tipo() {
        return "MOVIMIENTO_INVENTARIO";
    }
}
