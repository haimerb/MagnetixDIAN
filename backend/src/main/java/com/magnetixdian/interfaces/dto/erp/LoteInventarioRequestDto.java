package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoteInventarioRequestDto(String productoId, String numeroLote, LocalDate fechaVencimiento, LocalDate fechaFabricacion, BigDecimal cantidad, BigDecimal costoUnitario, String bodega, String estado, String observaciones) {}