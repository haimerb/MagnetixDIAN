package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RequisicionRequestDto(String numero, String solicitanteId, String solicitanteNombre, Long centroCostoId, LocalDate fecha, LocalDate fechaRequerida, String observaciones, List<RequisicionLineaRequestDto> lineas) {}