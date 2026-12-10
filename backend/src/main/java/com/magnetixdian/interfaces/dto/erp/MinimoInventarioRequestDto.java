package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;

public record MinimoInventarioRequestDto(String productoId, String bodega, BigDecimal stockMinimo, BigDecimal stockMaximo, BigDecimal puntoReorden, String proveedorPreferidoId, Integer diasEntrega, Boolean activo) {}