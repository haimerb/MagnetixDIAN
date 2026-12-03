package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EstadoFinancieroComparativoDto(
        String titulo,
        LocalDate desdeActual,
        LocalDate hastaActual,
        LocalDate desdeComparativo,
        LocalDate hastaComparativo,
        List<GrupoEstadoComparativoDto> grupos,
        BigDecimal totalActual,
        BigDecimal totalComparativo) {
}