package com.magnetixdian.application;

import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCobroClienteJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCobroClienteRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPagoProveedorJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPagoProveedorRepository;
import com.magnetixdian.infrastructure.persistence.FacturaJpa;
import com.magnetixdian.infrastructure.persistence.FacturaPorPagarJpa;
import com.magnetixdian.infrastructure.persistence.FacturaPorPagarRepository;
import com.magnetixdian.infrastructure.persistence.FacturaRepository;
import com.magnetixdian.infrastructure.persistence.PagoFacturaJpa;
import com.magnetixdian.infrastructure.persistence.PagoFacturaPorPagarJpa;
import com.magnetixdian.infrastructure.persistence.PagoFacturaPorPagarRepository;
import com.magnetixdian.infrastructure.persistence.PagoFacturaRepository;
import com.magnetixdian.interfaces.dto.ArApAgingDto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class ServicioArApAging {

    private static final Set<String> ESTADOS_AR_EXCLUIDOS = Set.of("BORRADOR", "RECHAZADO", "ANULADA", "PAGADA");
    private static final Set<String> ESTADOS_AP_EXCLUIDOS = Set.of("ANULADA", "PAGADA", "CANCELADA");
    private static final BigDecimal CERO = BigDecimal.ZERO;

    private final FacturaRepository facturaRepository;
    private final FacturaPorPagarRepository facturaPorPagarRepository;
    private final PagoFacturaRepository pagoFacturaRepository;
    private final PagoFacturaPorPagarRepository pagoFacturaPorPagarRepository;
    private final ErpCobroClienteRepository erpCobroClienteRepository;
    private final ErpPagoProveedorRepository erpPagoProveedorRepository;

    public ServicioArApAging(FacturaRepository facturaRepository,
                             FacturaPorPagarRepository facturaPorPagarRepository,
                             PagoFacturaRepository pagoFacturaRepository,
                             PagoFacturaPorPagarRepository pagoFacturaPorPagarRepository,
                             ErpCobroClienteRepository erpCobroClienteRepository,
                             ErpPagoProveedorRepository erpPagoProveedorRepository) {
        this.facturaRepository = facturaRepository;
        this.facturaPorPagarRepository = facturaPorPagarRepository;
        this.pagoFacturaRepository = pagoFacturaRepository;
        this.pagoFacturaPorPagarRepository = pagoFacturaPorPagarRepository;
        this.erpCobroClienteRepository = erpCobroClienteRepository;
        this.erpPagoProveedorRepository = erpPagoProveedorRepository;
    }

    public ArApAgingDto arApAging(Long empresaId) {
        LocalDate hoy = LocalDate.now();
        List<ArApAgingDto.AgingLine> ar = ar(empresaId, hoy);
        List<ArApAgingDto.AgingLine> ap = ap(empresaId, hoy);
        return new ArApAgingDto(ar, ap, totales(ar), totales(ap));
    }

    private List<ArApAgingDto.AgingLine> ar(Long empresaId, LocalDate hoy) {
        List<ArApAgingDto.AgingLine> lineas = new ArrayList<>();
        for (FacturaJpa factura : facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(empresaId)) {
            if (!"01".equals(factura.getTipoDocumento())) continue;
            if (factura.isFacturaPagada()) continue;
            if (ESTADOS_AR_EXCLUIDOS.contains(factura.getEstado())) continue;
            BigDecimal pagos = pagosAr(factura.getId());
            BigDecimal saldo = saldo(factura.getTotalPagar(), pagos, factura.getSaldoPendiente());
            if (saldo.compareTo(CERO) <= 0) continue;
            lineas.add(new ArApAgingDto.AgingLine(
                    factura.getId(),
                    factura.getNumeroCompleto(),
                    factura.getAdquirenteNumDoc(),
                    factura.getAdquirenteNombre(),
                    factura.getFechaEmision(),
                    factura.getFechaVencimiento(),
                    n(factura.getTotalPagar()),
                    pagos,
                    saldo,
                    bucket(factura.getFechaVencimiento(), hoy),
                    factura.isFacturaPagada() || saldo.compareTo(CERO) == 0,
                    factura.getPagoId()
            ));
        }
        return lineas;
    }

    private List<ArApAgingDto.AgingLine> ap(Long empresaId, LocalDate hoy) {
        List<ArApAgingDto.AgingLine> lineas = new ArrayList<>();
        for (FacturaPorPagarJpa factura : facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(empresaId)) {
            if (factura.isFacturaPagada()) continue;
            if (ESTADOS_AP_EXCLUIDOS.contains(factura.getEstado())) continue;
            BigDecimal pagos = pagosAp(factura.getId());
            BigDecimal saldo = saldo(factura.getTotal(), pagos, factura.getSaldoPendiente());
            if (saldo.compareTo(CERO) <= 0) continue;
            lineas.add(new ArApAgingDto.AgingLine(
                    factura.getId(),
                    factura.getNumero(),
                    factura.getProveedorId(),
                    factura.getProveedorNombre(),
                    factura.getFechaEmision(),
                    factura.getFechaVencimiento(),
                    n(factura.getTotal()),
                    pagos,
                    saldo,
                    bucket(factura.getFechaVencimiento(), hoy),
                    factura.isFacturaPagada() || saldo.compareTo(CERO) == 0,
                    factura.getPagoId()
            ));
        }
        return lineas;
    }

    private BigDecimal pagosAr(Long facturaId) {
        BigDecimal pagos = pagoFacturaRepository.findByFacturaId(facturaId).stream()
                .map(PagoFacturaJpa::getValor)
                .filter(Objects::nonNull)
                .reduce(CERO, BigDecimal::add);
        return pagos.add(erpCobroClienteRepository.findByFacturaId(facturaId).stream()
                .map(ErpCobroClienteJpa::getValor)
                .filter(Objects::nonNull)
                .reduce(CERO, BigDecimal::add));
    }

    private BigDecimal pagosAp(Long facturaPorPagarId) {
        BigDecimal pagos = pagoFacturaPorPagarRepository.findByFacturaPorPagarId(facturaPorPagarId).stream()
                .map(PagoFacturaPorPagarJpa::getValor)
                .filter(Objects::nonNull)
                .reduce(CERO, BigDecimal::add);
        return pagos.add(erpPagoProveedorRepository.findByFacturaPagarId(facturaPorPagarId).stream()
                .map(ErpPagoProveedorJpa::getValor)
                .filter(Objects::nonNull)
                .reduce(CERO, BigDecimal::add));
    }

    private BigDecimal saldo(BigDecimal total, BigDecimal pagos, BigDecimal saldoPendiente) {
        if (saldoPendiente != null) return saldoPendiente.max(CERO);
        return n(total).subtract(n(pagos)).max(CERO);
    }

    private BigDecimal n(BigDecimal valor) {
        return valor == null ? CERO : valor;
    }

    private String bucket(LocalDate fechaVencimiento, LocalDate hoy) {
        if (fechaVencimiento == null) return "SIN_VENCIMIENTO";
        long dias = ChronoUnit.DAYS.between(fechaVencimiento, hoy);
        if (dias <= 30) return "0-30";
        if (dias <= 60) return "31-60";
        if (dias <= 90) return "61-90";
        return "90+";
    }

    private ArApAgingDto.AgingBucket totales(List<ArApAgingDto.AgingLine> lineas) {
        BigDecimal d0a30 = CERO;
        BigDecimal d31a60 = CERO;
        BigDecimal d61a90 = CERO;
        BigDecimal d90mas = CERO;
        BigDecimal sinVencimiento = CERO;
        BigDecimal total = CERO;
        for (ArApAgingDto.AgingLine linea : lineas) {
            BigDecimal saldo = linea.saldoPendiente();
            total = total.add(saldo);
            switch (linea.bucket()) {
                case "0-30" -> d0a30 = d0a30.add(saldo);
                case "31-60" -> d31a60 = d31a60.add(saldo);
                case "61-90" -> d61a90 = d61a90.add(saldo);
                case "90+" -> d90mas = d90mas.add(saldo);
                default -> sinVencimiento = sinVencimiento.add(saldo);
            }
        }
        return new ArApAgingDto.AgingBucket(d0a30, d31a60, d61a90, d90mas, sinVencimiento, total);
    }
}
