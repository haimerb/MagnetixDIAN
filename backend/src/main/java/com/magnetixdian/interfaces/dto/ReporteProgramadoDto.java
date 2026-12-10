package com.magnetixdian.interfaces.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record ReporteProgramadoDto(
        String id,
        String nombre,
        String reporte,
        String formato,
        String frecuencia, // DIARIA, SEMANAL, MENSUAL
        Integer diaSemana, // 1=Lunes ... 7=Domingo (para SEMANAL)
        Integer diaMes, // 1-28 (para MENSUAL)
        String hora, // HH:mm
        String[] destinatarios,
        Map<String, Object> filtros,
        boolean activo,
        LocalDateTime creadoEn,
        LocalDateTime ultimaEjecucion
) {}