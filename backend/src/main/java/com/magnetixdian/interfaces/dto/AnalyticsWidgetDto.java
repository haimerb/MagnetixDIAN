package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.util.Map;

public record AnalyticsWidgetDto(
        String id,
        String nombre,
        String tipo, // KPI, CHART, TABLE
        String icono,
        boolean porDefecto,
        Map<String, Object> configuracion
) {
    public record DataPoint(
            String label,
            BigDecimal valor
    ) {}
}