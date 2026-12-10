package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AplicarPagoRequest(
        LocalDate fecha,
        BigDecimal valorTotal,
        String referencia,
        String observaciones,
        List<AplicacionFactura> aplicaciones
) {
    public record AplicacionFactura(
            Long facturaId,
            BigDecimal valorAplicado
    ) {
    }
}