package com.magnetixdian.interfaces.dto.erp;

public record BodegaRequestDto(String codigo, String nombre, String direccion, String responsableId, String responsableNombre, Boolean activa, Boolean esPrincipal, String observaciones) {}