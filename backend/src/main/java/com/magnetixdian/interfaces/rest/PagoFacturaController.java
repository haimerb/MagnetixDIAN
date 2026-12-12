package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.ServicioPagosArAp;
import com.magnetixdian.infrastructure.persistence.PagoFacturaJpa;
import com.magnetixdian.interfaces.dto.AplicarPagoRequest;
import com.magnetixdian.interfaces.dto.AplicarPagoResponse;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/contabilidad")
public class PagoFacturaController {

    private final ServicioPagosArAp servicio;
    private final AutorizacionEmpresa autorizacion;

    public PagoFacturaController(ServicioPagosArAp servicio, AutorizacionEmpresa autorizacion) {
        this.servicio = servicio;
        this.autorizacion = autorizacion;
    }

    @PostMapping("/pagos-factura")
    public ResponseEntity<PagoFacturaJpa> registrar(@PathVariable Long empresaId,
                                                    @RequestBody PagoFacturaJpa pago,
                                                    Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicio.registrarPagoAr(empresaId, pago));
    }

    @PostMapping("/aplicar-pago")
    public ResponseEntity<AplicarPagoResponse> aplicarPago(@PathVariable Long empresaId,
                                                           @RequestBody AplicarPagoRequest request,
                                                           Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicio.aplicarPagoAr(empresaId, request));
    }
}
