package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.util.List;

public record AnalyticsAlertaRequestDto(
        String kpiId,
        String tipo, // "UMBRAL_SUPERIOR", "UMBRAL_INFERIOR", "VARIACION_PORCENTUAL"
        BigDecimal umbral,
        String operador, // "MAYOR_QUE", "MENOR_QUE", "MAYOR_IGUAL", "MENOR_IGUAL"
        String severidad, // "INFO", "WARNING", "CRITICAL"
        String mensaje,
        List<String> destinatarios
) {}