package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;

public record CotizacionLineaDto(Long id, Long cotizacionId, String productoId, String productoNombre, String descripcion, BigDecimal cantidad, BigDecimal precioUnitario, BigDecimal descuentoPorcentaje, String impuestoCodigo, BigDecimal subtotal, BigDecimal impuestos, BigDecimal total) {}