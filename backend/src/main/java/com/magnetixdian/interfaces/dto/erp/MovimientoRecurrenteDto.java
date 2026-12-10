package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record MovimientoRecurrenteDto(
        Long id,
        Long empresaId,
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
        Boolean activo,
        java.time.LocalDate ultimaEjecucion,
        Integer vecesEjecutado,
        Integer maxEjecuciones,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}