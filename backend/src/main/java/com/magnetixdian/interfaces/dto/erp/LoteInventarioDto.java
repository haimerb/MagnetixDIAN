package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record LoteInventarioDto(Long id, Long empresaId, String productoId, String numeroLote, LocalDate fechaVencimiento, LocalDate fechaFabricacion, BigDecimal cantidad, BigDecimal costoUnitario, String bodega, String estado, String observaciones, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}