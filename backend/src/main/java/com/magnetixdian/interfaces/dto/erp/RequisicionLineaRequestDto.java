package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;

public record RequisicionLineaRequestDto(String productoId, String productoNombre, String descripcion, BigDecimal cantidad, BigDecimal precioReferencia, String impuestoCodigo) {}