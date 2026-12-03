package com.magnetixdian.domain.erp.evento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ImpuestoCausadoEvent(
        Long empresaId,
        Long causacionId,
        String impuestoCodigo,
        String conceptoCodigo,
        String origen,
        Long origenId,
        Long terceroId,
        String periodo,
        LocalDate fecha,
        BigDecimal baseImponible,
        BigDecimal tarifa,
        BigDecimal valor,
        OffsetDateTime ocurridoEn) implements EventoDominioErp {
    @Override
    public String tipo() {
        return "IMPUESTO_CAUSADO";
    }
}