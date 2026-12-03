package com.magnetixdian.domain.erp.evento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ActivoDadoBajaEvent(
        Long empresaId,
        Long activoId,
        String codigo,
        String categoria,
        LocalDate fechaBaja,
        BigDecimal valorAdquisicion,
        BigDecimal depreciacionAcumulada,
        BigDecimal valorLibros,
        OffsetDateTime ocurridoEn) implements EventoDominioErp {
    @Override
    public String tipo() {
        return "ACTIVO_DADO_BAJA";
    }
}
