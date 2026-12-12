package com.magnetixdian.interfaces.dto;

import java.util.List;

public record GuardarConciliacionTesoreriaRequest(
        ResultadoConciliacionTesoreriaDto resultado,
        List<MovimientoTesoreriaDto> movimientosBanco
) {
}