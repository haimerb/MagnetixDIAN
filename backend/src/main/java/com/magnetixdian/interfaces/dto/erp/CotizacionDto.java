package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record CotizacionDto(Long id, Long empresaId, String numero, Long oportunidadId, String clienteId, String clienteNombre, LocalDate fecha, LocalDate fechaVencimiento, String estado, BigDecimal subtotal, BigDecimal impuestos, BigDecimal total, String moneda, String asignadoA, String observaciones, List<CotizacionLineaDto> lineas, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}