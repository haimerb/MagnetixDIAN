package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;

public record RequisicionLineaDto(Long id, Long requisicionId, int numeroLinea, String productoId, String productoNombre, String descripcion, BigDecimal cantidad, BigDecimal precioReferencia, String impuestoCodigo) {}