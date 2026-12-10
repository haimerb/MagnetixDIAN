package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AnalyticsComparativoDto(
        String metricaId,
        String metricaNombre,
        LocalDate fechaDesdeActual,
        LocalDate fechaHastaActual,
        LocalDate fechaDesdeAnterior,
        LocalDate fechaHastaAnterior,
        BigDecimal valorActual,
        BigDecimal valorAnterior,
        BigDecimal variacionAbsoluta,
        BigDecimal variacionPorcentual,
        List<PuntoSerie> serieActual,
        List<PuntoSerie> serieAnterior
) {
    public record PuntoSerie(
            LocalDate fecha,
            BigDecimal valor
    ) {}
}