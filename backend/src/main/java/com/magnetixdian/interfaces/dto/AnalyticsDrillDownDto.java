package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AnalyticsDrillDownDto(
        String kpiId,
        String kpiNombre,
        BigDecimal valorTotal,
        String unidad,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        List<DetalleItem> items
) {
    public record DetalleItem(
            String id,
            String label,
            BigDecimal valor,
            String unidad,
            String descripcion,
            LocalDate fecha,
            String categoria
    ) {}
}