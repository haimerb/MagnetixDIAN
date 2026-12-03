package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.util.List;

public record GrupoEstadoComparativoDto(
        String nombre,
        List<CuentaComparativaDto> cuentas,
        BigDecimal totalActual,
        BigDecimal totalComparativo) {
}