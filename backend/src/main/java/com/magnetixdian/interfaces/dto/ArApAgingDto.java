package com.magnetixdian.interfaces.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ArApAgingDto(
        List<AgingLine> ar,
        List<AgingLine> ap,
        AgingBucket totalesAr,
        AgingBucket totalesAp
) {
    public record AgingLine(
            Long id,
            String numero,
            String terceroId,
            String terceroNombre,
            LocalDate fechaEmision,
            LocalDate fechaVencimiento,
            BigDecimal total,
            BigDecimal pagos,
            BigDecimal saldoPendiente,
            String bucket,
            boolean facturaPagada,
            Long pagoId
    ) {
    }

    public record AgingBucket(
            BigDecimal d0a30,
            BigDecimal d31a60,
            BigDecimal d61a90,
            BigDecimal d90mas,
            BigDecimal sinVencimiento,
            BigDecimal total
    ) {
    }
}
