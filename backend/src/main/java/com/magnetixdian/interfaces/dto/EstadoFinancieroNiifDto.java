package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EstadoFinancieroNiifDto(
        String titulo,
        LocalDate fechaCorte,
        BigDecimal totalActivo,
        BigDecimal totalPasivoPatrimonio,
        boolean ecuacionCuadra,
        BigDecimal resultadoEjercicio) {
}