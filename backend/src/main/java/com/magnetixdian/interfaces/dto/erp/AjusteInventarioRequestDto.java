package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;

public record AjusteInventarioRequestDto(String bodega, String productoId, String tipo, BigDecimal cantidad, BigDecimal costoUnitario, String motivo, String referenciaTipo, String referenciaId) {}