package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;

public record CotizacionLineaRequestDto(String productoId, String productoNombre, String descripcion, BigDecimal cantidad, BigDecimal precioUnitario, BigDecimal descuentoPorcentaje, String impuestoCodigo) {}