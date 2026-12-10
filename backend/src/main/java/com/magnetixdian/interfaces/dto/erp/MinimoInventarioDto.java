package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MinimoInventarioDto(Long id, Long empresaId, String productoId, String bodega, BigDecimal stockMinimo, BigDecimal stockMaximo, BigDecimal puntoReorden, String proveedorPreferidoId, Integer diasEntrega, Boolean activo, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}