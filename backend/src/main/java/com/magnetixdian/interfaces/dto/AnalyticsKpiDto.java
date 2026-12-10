package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.util.List;

public record AnalyticsKpiDto(
        String id,
        String nombre,
        BigDecimal valor,
        String unidad,
        String icono,
        String color,
        String subtitulo,
        String drillDownId,
        List<AnalyticsKpiDto> children
) {}