package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record RequisicionDto(Long id, Long empresaId, String numero, String solicitanteId, String solicitanteNombre, Long centroCostoId, LocalDate fecha, LocalDate fechaRequerida, String estado, String aprobadoPor, LocalDate fechaAprobacion, String motivoRechazo, String observaciones, List<RequisicionLineaDto> lineas, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}