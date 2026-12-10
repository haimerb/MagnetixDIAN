package com.magnetixdian.interfaces.dto;

import java.util.Map;

public record ReporteProgramadoRequestDto(
        String nombre,
        String reporte,
        String formato,
        String frecuencia,
        Integer diaSemana,
        Integer diaMes,
        String hora,
        String[] destinatarios,
        Map<String, Object> filtros
) {}