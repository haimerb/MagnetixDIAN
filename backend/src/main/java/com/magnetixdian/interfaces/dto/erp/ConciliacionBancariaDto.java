package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record ConciliacionBancariaDto(
        Long id,
        Long empresaId,
        Long cuentaBancariaId,
        LocalDate fecha,
        BigDecimal saldoBanco,
        BigDecimal saldoLibro,
        BigDecimal diferencia,
        String estado,
        String observaciones,
        List<ConciliacionLineaDto> lineas,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public record ConciliacionLineaDto(
            Long id,
            LocalDate fecha,
            String referencia,
            BigDecimal valorBanco,
            BigDecimal valorLibro,
            BigDecimal diferencia,
            String estado,
            String descripcion,
            OffsetDateTime createdAt
    ) {}
}