package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record OportunidadDto(Long id, Long empresaId, String numero, Long leadId, String clienteId, String clienteNombre, String nombre, String estado, LocalDate fechaEstimadaCierre, BigDecimal valorEstimado, BigDecimal probabilidad, String etapa, String productoInteres, String asignadoA, LocalDate fechaCierreReal, String motivoPerdida, String observaciones, java.time.OffsetDateTime createdAt, java.time.OffsetDateTime updatedAt) {}