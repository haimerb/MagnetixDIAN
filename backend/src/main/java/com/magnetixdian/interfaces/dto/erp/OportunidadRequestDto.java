package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OportunidadRequestDto(String numero, Long leadId, String clienteId, String clienteNombre, String nombre, LocalDate fechaEstimadaCierre, BigDecimal valorEstimado, BigDecimal probabilidad, String etapa, String productoInteres, String asignadoA, String observaciones) {}