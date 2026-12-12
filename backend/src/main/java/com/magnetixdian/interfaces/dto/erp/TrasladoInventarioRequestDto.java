package com.magnetixdian.interfaces.dto.erp;
import java.math.BigDecimal;
import java.time.LocalDate;
public record TrasladoInventarioRequestDto(String bodegaOrigen, String bodegaDestino, String productoId, String descripcion, BigDecimal cantidad, LocalDate fecha, String observaciones) {}
