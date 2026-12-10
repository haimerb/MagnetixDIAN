package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MatchTresViasDto(
        Long compraId,
        String numeroCompra,
        String proveedorNombre,
        BigDecimal totalCompra,
        BigDecimal totalRecibido,
        BigDecimal totalFacturado,
        String estadoMatch,
        List<DiferenciaMatch> diferencias
) {
    public record DiferenciaMatch(
            String tipo,
            String descripcion,
            BigDecimal valorEsperado,
            BigDecimal valorReal,
            BigDecimal diferencia
    ) {}
}