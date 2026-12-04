package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.ServicioArApAging;
import com.magnetixdian.interfaces.dto.ArApAgingDto;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/contabilidad")
public class ArApAgingController {

    private final ServicioArApAging servicio;
    private final AutorizacionEmpresa autorizacion;

    public ArApAgingController(ServicioArApAging servicio, AutorizacionEmpresa autorizacion) {
        this.servicio = servicio;
        this.autorizacion = autorizacion;
    }

    @GetMapping("/ar-ap-aging")
    public ResponseEntity<ArApAgingDto> arApAging(@PathVariable Long empresaId, Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicio.arApAging(empresaId));
    }
}
