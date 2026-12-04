package com.magnetixdian.interfaces.rest;

import com.magnetixdian.infrastructure.persistence.FacturaPorPagarJpa;
import com.magnetixdian.infrastructure.persistence.FacturaPorPagarRepository;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/empresas/{empresaId}/contabilidad/facturas-por-pagar")
public class FacturaPorPagarController {

    private final FacturaPorPagarRepository repository;
    private final AutorizacionEmpresa autorizacion;

    public FacturaPorPagarController(FacturaPorPagarRepository repository, AutorizacionEmpresa autorizacion) {
        this.repository = repository;
        this.autorizacion = autorizacion;
    }

    @GetMapping
    public ResponseEntity<List<FacturaPorPagarJpa>> listar(@PathVariable Long empresaId, Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(repository.findByEmpresaIdOrderByCreatedAtDesc(empresaId));
    }

    @PostMapping
    public ResponseEntity<FacturaPorPagarJpa> crear(@PathVariable Long empresaId,
                                                    @RequestBody FacturaPorPagarJpa factura,
                                                    Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        factura.setEmpresaId(empresaId);
        if (factura.getSaldoPendiente() == null) factura.setSaldoPendiente(factura.getTotal());
        return ResponseEntity.ok(repository.save(factura));
    }
}
