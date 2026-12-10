package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CotizacionRequestDto(String numero, Long oportunidadId, String clienteId, String clienteNombre, LocalDate fecha, LocalDate fechaVencimiento, String moneda, String asignadoA, String observaciones, List<CotizacionLineaRequestDto> lineas) {}