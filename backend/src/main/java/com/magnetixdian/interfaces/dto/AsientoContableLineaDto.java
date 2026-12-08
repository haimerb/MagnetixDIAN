package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;

public record AsientoContableLineaDto(
        Long id,
        String codigoCuenta,
        String nombreCuenta,
        String descripcion,
        BigDecimal debito,
        BigDecimal credito,
        Long centroCostoId,
        Long terceroId,
        BigDecimal baseImponible,
        String impuestoCodigo) {

    public AsientoContableLineaDto(Long id, String codigoCuenta, String nombreCuenta,
                                   String descripcion, BigDecimal debito, BigDecimal credito) {
        this(id, codigoCuenta, nombreCuenta, descripcion, debito, credito, null, null, null, null);
    }
}
