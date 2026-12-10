package com.magnetixdian.interfaces.dto.erp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

public record LeadDto(Long id, Long empresaId, String numero, String clienteId, String clienteNombre, String clienteEmail, String clienteTelefono, String clienteDireccion, String estado, String fuente, String asignadoA, java.time.LocalDate fechaEstimadaCierre, String observaciones, java.time.LocalDate fechaPrimerContacto, java.time.LocalDateTime fechaUltimoContacto, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}