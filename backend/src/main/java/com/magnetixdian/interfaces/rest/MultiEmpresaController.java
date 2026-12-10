package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.ServicioMultiEmpresa;
import com.magnetixdian.interfaces.dto.CambiarEmpresaRequestDto;
import com.magnetixdian.interfaces.dto.CambiarEmpresaResponseDto;
import com.magnetixdian.interfaces.dto.EmpresaAccesoDto;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth/empresas")
public class MultiEmpresaController {

    private final ServicioMultiEmpresa servicio;

    public MultiEmpresaController(ServicioMultiEmpresa servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public ResponseEntity<List<EmpresaAccesoDto>> listarMisEmpresas(Authentication authentication) {
        return ResponseEntity.ok(servicio.listarEmpresasUsuario(authentication.getName()));
    }

    @PostMapping("/cambiar")
    public ResponseEntity<CambiarEmpresaResponseDto> cambiarEmpresa(Authentication authentication,
                                                                     @RequestBody CambiarEmpresaRequestDto request) {
        return ResponseEntity.ok(servicio.cambiarEmpresaActual(authentication.getName(), request.empresaId()));
    }
}