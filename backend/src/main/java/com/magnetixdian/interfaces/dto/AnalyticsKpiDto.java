package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;

public record AnalyticsKpiDto(
        String id,
        String nombre,
        BigDecimal valor,
        String unidad,
        String icono,
        String color,
        String subtitulo
) {}