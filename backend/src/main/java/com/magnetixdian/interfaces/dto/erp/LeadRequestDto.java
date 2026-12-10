package com.magnetixdian.interfaces.dto.erp;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LeadRequestDto(String numero, String clienteId, String clienteNombre, String clienteEmail, String clienteTelefono, String clienteDireccion, String fuente, String asignadoA, LocalDate fechaEstimadaCierre, String observaciones) {}