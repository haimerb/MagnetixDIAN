package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.util.List;

public record AplicarPagoResponse(
        BigDecimal valorTotalAplicado,
        BigDecimal valorSinAplicar,
        List<ResultadoAplicacion> resultados
) {
    public record ResultadoAplicacion(
            Long facturaId,
            String numeroFactura,
            BigDecimal saldoAnterior,
            BigDecimal valorAplicado,
            BigDecimal saldoResultante,
            boolean facturaPagada,
            String estado
    ) {
    }
}