package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record AnalyticsAlertaDto(
        String id,
        String kpiId,
        String kpiNombre,
        String tipo, // "UMBRAL_SUPERIOR", "UMBRAL_INFERIOR", "VARIACION_PORCENTUAL"
        BigDecimal umbral,
        String operador, // "MAYOR_QUE", "MENOR_QUE", "MAYOR_IGUAL", "MENOR_IGUAL"
        BigDecimal valorActual,
        String severidad, // "INFO", "WARNING", "CRITICAL"
        String mensaje,
        boolean activa,
        OffsetDateTime creadaEn,
        OffsetDateTime ultimaActivacion,
        List<String> destinatarios
) {}