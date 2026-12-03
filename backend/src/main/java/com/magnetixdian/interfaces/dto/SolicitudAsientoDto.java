package com.magnetixdian.interfaces.dto;

import java.time.LocalDate;
import java.util.List;

public record SolicitudAsientoDto(
        LocalDate fecha,
        String descripcion,
        String tipoEvento,
        List<SolicitudLineaAsientoDto> lineas,
        String origen,
        Long origenId,
        String estado) {

    public SolicitudAsientoDto(LocalDate fecha, String descripcion, String tipoEvento,
                               List<SolicitudLineaAsientoDto> lineas, String origen, Long origenId) {
        this(fecha, descripcion, tipoEvento, lineas, origen, origenId, null);
    }
}
