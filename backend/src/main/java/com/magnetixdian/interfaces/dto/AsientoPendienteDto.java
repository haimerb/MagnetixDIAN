package com.magnetixdian.interfaces.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record AsientoPendienteDto(
        Long id,
        String origen,
        Long origenId,
        String tipoEvento,
        LocalDate fecha,
        String estado,
        int intentos,
        String ultimoError,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {
}
