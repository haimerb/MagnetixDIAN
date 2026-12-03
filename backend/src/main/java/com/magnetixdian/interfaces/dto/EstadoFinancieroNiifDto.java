package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EstadoFinancieroNiifDto(
        String titulo,
        LocalDate fechaCorte,
        BigDecimal totalActivo,
        BigDecimal totalPasivo,
        BigDecimal totalPatrimonio,
        BigDecimal totalPasivoPatrimonio,
        BigDecimal resultadoEjercicio,
        boolean ecuacionCuadra,
        BigDecimal totalActivoCorriente,
        BigDecimal totalActivoNoCorriente,
        BigDecimal totalPasivoCorriente,
        BigDecimal totalPasivoNoCorriente,
        List<GrupoEstadoDto> grupos) {
}
