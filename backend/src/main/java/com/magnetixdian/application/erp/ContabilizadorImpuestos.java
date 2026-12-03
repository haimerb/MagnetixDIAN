package com.magnetixdian.application.erp;

import com.magnetixdian.application.ServicioAsientos;
import com.magnetixdian.application.ServicioAsientosPendientes;
import com.magnetixdian.domain.contabilidad.PlanCuentas;
import com.magnetixdian.domain.erp.evento.ImpuestoCausadoEvent;
import com.magnetixdian.interfaces.dto.SolicitudAsientoDto;
import com.magnetixdian.interfaces.dto.SolicitudLineaAsientoDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class ContabilizadorImpuestos {

    public static final String ORIGEN_IMPUESTO = "IMPUESTO";
    public static final String TIPO_IVA_GENERADO = "IVA_GENERADO";
    public static final String TIPO_IVA_DESCONTABLE = "IVA_DESCONTABLE";
    public static final String TIPO_RETENCION_FUENTE = "RETENCION_FUENTE";
    public static final String TIPO_RETENCION_IVA = "RETENCION_IVA";
    public static final String TIPO_RETENCION_ICA = "RETENCION_ICA";

    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final Logger log = LoggerFactory.getLogger(ContabilizadorImpuestos.class);

    private final ServicioAsientos servicioAsientos;
    private final ServicioAsientosPendientes pendientes;

    public ContabilizadorImpuestos(ServicioAsientos servicioAsientos) {
        this(servicioAsientos, null);
    }

    @Autowired
    public ContabilizadorImpuestos(ServicioAsientos servicioAsientos, ServicioAsientosPendientes pendientes) {
        this.servicioAsientos = servicioAsientos;
        this.pendientes = pendientes;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarImpuestoCausado(ImpuestoCausadoEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.causacionId() == null) {
            return;
        }
        String impuestoCodigo = evento.impuestoCodigo();
        String origen = evento.origen();
        BigDecimal valor = escala(evento.valor());
        if (valor.signum() <= 0) {
            return;
        }
        Long terceroId = evento.terceroId();
        LocalDate fecha = evento.fecha();
        String descripcionBase = "Causación " + impuestoCodigo + " " + evento.conceptoCodigo()
                + " origen " + origen + " " + evento.origenId();
        List<SolicitudLineaAsientoDto> lineas = new ArrayList<>();
        String tipoEvento;
        switch (impuestoCodigo) {
            case "01" -> {
                if ("FACTURA".equalsIgnoreCase(origen) || "NOTA_DEBITO".equalsIgnoreCase(origen)) {
                    lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.CLIENTES,
                            descripcionBase + " - IVA generado", valor, CERO, null, terceroId, valor, "IVA"));
                    lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.IVA_GENERADO,
                            descripcionBase, CERO, valor, null, null, valor, "IVA"));
                    tipoEvento = TIPO_IVA_GENERADO;
                } else if ("COMPRA".equalsIgnoreCase(origen) || "NOTA_CREDITO_PROVEEDOR".equalsIgnoreCase(origen)) {
                    lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.IVA_DESCONTABLE,
                            descripcionBase + " - IVA descontable", valor, CERO, null, null, valor, "IVA"));
                    lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.PROVEEDORES,
                            descripcionBase, CERO, valor, null, terceroId, valor, "IVA"));
                    tipoEvento = TIPO_IVA_DESCONTABLE;
                } else {
                    log.warn("Origen no reconocido para IVA: {}", origen);
                    return;
                }
            }
            case "05" -> {
                lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.RETENCION_FUENTE,
                        descripcionBase + " - Retención en la fuente", CERO, valor, null, null, valor, "RETENCION"));
                if (terceroId != null) {
                    String cuentaTercero = esOrigenVenta(origen) ? PlanCuentas.CLIENTES : PlanCuentas.PROVEEDORES;
                    lineas.add(new SolicitudLineaAsientoDto(cuentaTercero,
                            descripcionBase, valor, CERO, null, terceroId, valor, "RETENCION"));
                } else {
                    lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.CAJA,
                            descripcionBase, valor, CERO, null, null, valor, "RETENCION"));
                }
                tipoEvento = TIPO_RETENCION_FUENTE;
            }
            case "06" -> {
                lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.RETENCIONES,
                        descripcionBase + " - Retención de IVA", CERO, valor, null, null, valor, "RETENCION"));
                if (terceroId != null) {
                    String cuentaTercero = esOrigenVenta(origen) ? PlanCuentas.CLIENTES : PlanCuentas.PROVEEDORES;
                    lineas.add(new SolicitudLineaAsientoDto(cuentaTercero,
                            descripcionBase, valor, CERO, null, terceroId, valor, "RETENCION"));
                } else {
                    lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.CAJA,
                            descripcionBase, valor, CERO, null, null, valor, "RETENCION"));
                }
                tipoEvento = TIPO_RETENCION_IVA;
            }
            case "07" -> {
                lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.RETENCIONES,
                        descripcionBase + " - Retención ICA", CERO, valor, null, null, valor, "RETENCION"));
                if (terceroId != null) {
                    String cuentaTercero = esOrigenVenta(origen) ? PlanCuentas.CLIENTES : PlanCuentas.PROVEEDORES;
                    lineas.add(new SolicitudLineaAsientoDto(cuentaTercero,
                            descripcionBase, valor, CERO, null, terceroId, valor, "RETENCION"));
                } else {
                    lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.CAJA,
                            descripcionBase, valor, CERO, null, null, valor, "RETENCION"));
                }
                tipoEvento = TIPO_RETENCION_ICA;
            }
            default -> {
                log.warn("Código de impuesto no soportado para contabilización: {}", impuestoCodigo);
                return;
            }
        }
        crearAsiento(evento.empresaId(), fecha, descripcionBase, tipoEvento, ORIGEN_IMPUESTO, evento.causacionId(), lineas);
    }

    private boolean esOrigenVenta(String origen) {
        return "FACTURA".equalsIgnoreCase(origen)
                || "NOTA_DEBITO".equalsIgnoreCase(origen)
                || "NOTA_CREDITO".equalsIgnoreCase(origen);
    }

    private void crearAsiento(Long empresaId, LocalDate fecha, String descripcion, String tipoEvento,
                              String origen, Long origenId, List<SolicitudLineaAsientoDto> lineas) {
        SolicitudAsientoDto solicitud = new SolicitudAsientoDto(
                fecha, descripcion, tipoEvento, lineas, origen, origenId);
        try {
            servicioAsientos.crear(empresaId, solicitud);
        } catch (RuntimeException ex) {
            log.warn("No se pudo contabilizar impuesto {} {}. Se programa reintento: {}",
                    origen, origenId, ex.getMessage());
            if (pendientes != null) {
                pendientes.registrar(empresaId, solicitud, ex.getMessage());
            }
        }
    }

    private static BigDecimal escala(BigDecimal valor) {
        return valor == null ? CERO : valor.setScale(2, RoundingMode.HALF_UP);
    }
}