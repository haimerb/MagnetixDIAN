package com.magnetixdian.application;

import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCobroClienteJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCobroClienteRepository;
import com.magnetixdian.infrastructure.persistence.FacturaJpa;
import com.magnetixdian.infrastructure.persistence.FacturaPorPagarJpa;
import com.magnetixdian.infrastructure.persistence.FacturaPorPagarRepository;
import com.magnetixdian.infrastructure.persistence.FacturaRepository;
import com.magnetixdian.infrastructure.persistence.PagoFacturaJpa;
import com.magnetixdian.infrastructure.persistence.PagoFacturaPorPagarJpa;
import com.magnetixdian.infrastructure.persistence.PagoFacturaPorPagarRepository;
import com.magnetixdian.infrastructure.persistence.PagoFacturaRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;

@Service
public class ServicioPagosArAp {

    private static final BigDecimal CERO = BigDecimal.ZERO;

    private final FacturaRepository facturaRepository;
    private final FacturaPorPagarRepository facturaPorPagarRepository;
    private final PagoFacturaRepository pagoFacturaRepository;
    private final PagoFacturaPorPagarRepository pagoFacturaPorPagarRepository;
    private final ErpCobroClienteRepository erpCobroClienteRepository;

    public ServicioPagosArAp(FacturaRepository facturaRepository,
                             FacturaPorPagarRepository facturaPorPagarRepository,
                             PagoFacturaRepository pagoFacturaRepository,
                             PagoFacturaPorPagarRepository pagoFacturaPorPagarRepository,
                             ErpCobroClienteRepository erpCobroClienteRepository) {
        this.facturaRepository = facturaRepository;
        this.facturaPorPagarRepository = facturaPorPagarRepository;
        this.pagoFacturaRepository = pagoFacturaRepository;
        this.pagoFacturaPorPagarRepository = pagoFacturaPorPagarRepository;
        this.erpCobroClienteRepository = erpCobroClienteRepository;
    }

    public PagoFacturaJpa registrarPagoAr(Long empresaId, PagoFacturaJpa pago) {
        FacturaJpa factura = facturaRepository.findById(pago.getFacturaId())
                .orElseThrow(() -> new IllegalArgumentException("Factura no encontrada"));
        pago.setEmpresaId(empresaId);
        PagoFacturaJpa guardado = pagoFacturaRepository.save(pago);
        recalcularAr(factura.getId(), guardado.getPagoId());
        return guardado;
    }

    public PagoFacturaPorPagarJpa registrarPagoAp(Long empresaId, PagoFacturaPorPagarJpa pago) {
        FacturaPorPagarJpa factura = facturaPorPagarRepository.findById(pago.getFacturaPorPagarId())
                .orElseThrow(() -> new IllegalArgumentException("Factura por pagar no encontrada"));
        pago.setEmpresaId(empresaId);
        PagoFacturaPorPagarJpa guardado = pagoFacturaPorPagarRepository.save(pago);
        recalcularAp(factura.getId(), guardado.getPagoId());
        return guardado;
    }

    public void recalcularAr(Long facturaId, Long pagoId) {
        FacturaJpa factura = facturaRepository.findById(facturaId)
                .orElseThrow(() -> new IllegalArgumentException("Factura no encontrada"));
        BigDecimal pagos = pagoFacturaRepository.findByFacturaId(facturaId).stream()
                .map(PagoFacturaJpa::getValor)
                .filter(Objects::nonNull)
                .reduce(CERO, BigDecimal::add)
                .add(erpCobroClienteRepository.findByFacturaId(facturaId).stream()
                        .map(ErpCobroClienteJpa::getValor)
                        .filter(Objects::nonNull)
                        .reduce(CERO, BigDecimal::add));
        BigDecimal saldo = factura.getTotalPagar().subtract(pagos).max(CERO);
        factura.setSaldoPendiente(saldo);
        factura.setFacturaPagada(saldo.compareTo(CERO) == 0);
        factura.setPagoId(pagoId);
        if (saldo.compareTo(CERO) == 0) factura.setEstado("PAGADA");
        facturaRepository.save(factura);
    }

    public void recalcularAp(Long facturaPorPagarId, Long pagoId) {
        FacturaPorPagarJpa factura = facturaPorPagarRepository.findById(facturaPorPagarId)
                .orElseThrow(() -> new IllegalArgumentException("Factura por pagar no encontrada"));
        BigDecimal pagos = pagoFacturaPorPagarRepository.findByFacturaPorPagarId(facturaPorPagarId).stream()
                .map(PagoFacturaPorPagarJpa::getValor)
                .filter(Objects::nonNull)
                .reduce(CERO, BigDecimal::add);
        BigDecimal saldo = factura.getTotal().subtract(pagos).max(CERO);
        factura.setSaldoPendiente(saldo);
        factura.setFacturaPagada(saldo.compareTo(CERO) == 0);
        factura.setPagoId(pagoId);
        if (saldo.compareTo(CERO) == 0) factura.setEstado("PAGADA");
        facturaPorPagarRepository.save(factura);
    }
}
