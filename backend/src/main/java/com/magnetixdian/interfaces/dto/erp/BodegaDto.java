package com.magnetixdian.interfaces.dto.erp;

import java.time.OffsetDateTime;

public record BodegaDto(Long id, Long empresaId, String codigo, String nombre, String direccion, String responsableId, String responsableNombre, Boolean activa, Boolean esPrincipal, String observaciones, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}