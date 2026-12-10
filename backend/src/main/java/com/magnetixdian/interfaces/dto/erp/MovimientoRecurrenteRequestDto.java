package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MovimientoRecurrenteRequestDto(
        Long cuentaBancariaId,
        String tipo,
        LocalDate fechaProxima,
        LocalDate fechaFin,
        Integer frecuenciaDias,
        BigDecimal valor,
        String tipoMovimiento,
        String descripcion,
        String referenciaTipo,
        String referenciaId,
        Integer maxEjecuciones
) {}