package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record AjusteInventarioDto(Long id, Long empresaId, String bodega, String productoId, String tipo, BigDecimal cantidad, BigDecimal costoUnitario, String motivo, String referenciaTipo, String referenciaId, OffsetDateTime createdAt) {}