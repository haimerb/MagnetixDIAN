package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;

public record CuentaComparativaDto(
        String codigo,
        String nombre,
        BigDecimal saldoActual,
        BigDecimal saldoComparativo) {
}
