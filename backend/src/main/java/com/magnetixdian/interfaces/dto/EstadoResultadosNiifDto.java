package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EstadoResultadosNiifDto(
        String titulo,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        BigDecimal totalIngresos,
        BigDecimal totalIngresosOperacionales,
        BigDecimal totalCostoVentas,
        BigDecimal utilidadBruta,
        BigDecimal totalGastosOperacionales,
        BigDecimal utilidadOperacional,
        BigDecimal totalGastosNoOperacionales,
        BigDecimal resultadoEjercicio,
        List<GrupoEstadoDto> grupos) {
}
