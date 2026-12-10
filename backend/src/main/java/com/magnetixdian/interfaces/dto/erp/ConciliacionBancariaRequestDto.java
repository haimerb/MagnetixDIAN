package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ConciliacionBancariaRequestDto(
        Long cuentaBancariaId,
        LocalDate fecha,
        BigDecimal saldoBanco,
        BigDecimal saldoLibro,
        String observaciones,
        List<ConciliacionLineaRequestDto> lineas
) {
    public record ConciliacionLineaRequestDto(
            Long movimientoTesoreriaId,
            Long movimientoBancoId,
            LocalDate fecha,
            String referencia,
            BigDecimal valorBanco,
            BigDecimal valorLibro,
            String estado,
            String descripcion
    ) {}
}