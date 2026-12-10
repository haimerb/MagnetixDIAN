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
import com.magnetixdian.infrastructure.persistence.PagoFacturaPorPagarRepository;
import com.magnetixdian.interfaces.dto.AplicarPagoRequest;
import com.magnetixdian.interfaces.dto.AplicarPagoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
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

    @Transactional
    public AplicarPagoResponse aplicarPagoAr(Long empresaId, AplicarPagoRequest request) {
        if (request == null || request.aplicaciones() == null || request.aplicaciones().isEmpty()) {
            throw new IllegalArgumentException("Debe especificar al menos una factura a la que aplicar el pago.");
        }
        if (request.valorTotal() == null || request.valorTotal().compareTo(CERO) <= 0) {
            throw new IllegalArgumentException("El valor total del pago debe ser mayor a cero.");
        }
        BigDecimal sumaAplicada = request.aplicaciones().stream()
                .map(AplicarPagoRequest.AplicacionFactura::valorAplicado)
                .filter(Objects::nonNull)
                .reduce(CERO, BigDecimal::add);
        if (sumaAplicada.compareTo(request.valorTotal()) > 0) {
            throw new IllegalArgumentException("La suma de los valores aplicados excede el valor total del pago.");
        }

        List<AplicarPagoResponse.ResultadoAplicacion> resultados = new ArrayList<>();
        BigDecimal valorSinAplicar = request.valorTotal().subtract(sumaAplicada);

        for (AplicarPagoRequest.AplicacionFactura app : request.aplicaciones()) {
            FacturaJpa factura = facturaRepository.findById(app.facturaId())
                    .orElseThrow(() -> new IllegalArgumentException("Factura no encontrada: " + app.facturaId()));
            if (!empresaId.equals(factura.getEmpresa().getId())) {
                throw new IllegalArgumentException("La factura no pertenece a la empresa.");
            }
            BigDecimal saldoAnterior = factura.getSaldoPendiente() != null ? factura.getSaldoPendiente() : factura.getTotalPagar();
            BigDecimal valorAplicado = app.valorAplicado() != null ? app.valorAplicado() : CERO;
            if (valorAplicado.compareTo(CERO) <= 0) {
                throw new IllegalArgumentException("El valor a aplicar debe ser mayor a cero para la factura " + app.facturaId());
            }
            if (valorAplicado.compareTo(saldoAnterior) > 0) {
                throw new IllegalArgumentException("El valor a aplicar excede el saldo pendiente de la factura " + factura.getNumeroCompleto());
            }

            PagoFacturaJpa pago = new PagoFacturaJpa();
            pago.setEmpresaId(empresaId);
            pago.setFacturaId(factura.getId());
            pago.setFecha(request.fecha() != null ? request.fecha() : java.time.LocalDate.now());
            pago.setValor(valorAplicado);
            pago.setReferencia(request.referencia());
            PagoFacturaJpa guardado = pagoFacturaRepository.save(pago);

            recalcularAr(factura.getId(), guardado.getPagoId());

            FacturaJpa facturaActualizada = facturaRepository.findById(factura.getId()).orElseThrow();
            BigDecimal saldoResultante = facturaActualizada.getSaldoPendiente() != null ? facturaActualizada.getSaldoPendiente() : CERO;

            resultados.add(new AplicarPagoResponse.ResultadoAplicacion(
                    factura.getId(),
                    factura.getNumeroCompleto(),
                    saldoAnterior,
                    valorAplicado,
                    saldoResultante,
                    facturaActualizada.isFacturaPagada(),
                    facturaActualizada.getEstado()
            ));
        }

        return new AplicarPagoResponse(sumaAplicada, valorSinAplicar, resultados);
    }
}
