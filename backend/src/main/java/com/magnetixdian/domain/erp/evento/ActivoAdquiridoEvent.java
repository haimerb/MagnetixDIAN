package com.magnetixdian.domain.erp.evento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ActivoAdquiridoEvent(
        Long empresaId,
        Long activoId,
        String codigo,
        String nombre,
        String categoria,
        LocalDate fechaAlta,
        BigDecimal valorAdquisicion,
        OffsetDateTime ocurridoEn) implements EventoDominioErp {
    @Override
    public String tipo() {
        return "ACTIVO_ADQUIRIDO";
    }
}
