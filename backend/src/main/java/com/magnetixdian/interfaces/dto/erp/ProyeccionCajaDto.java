package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProyeccionCajaDto(
        LocalDate fechaBase,
        LocalDate fechaHasta,
        BigDecimal saldoActual,
        List<PeriodoProyeccion> periodos
) {
    public record PeriodoProyeccion(
            String etiqueta,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            BigDecimal entradasEstimadas,
            BigDecimal salidasEstimadas,
            BigDecimal netoPeriodo,
            BigDecimal saldoProyectado,
            List<LineaProyeccion> lineas
    ) {
    }

    public record LineaProyeccion(
            String tipo,
            String concepto,
            String referencia,
            LocalDate fechaEstimada,
            BigDecimal valor,
            String estado
    ) {
    }
}