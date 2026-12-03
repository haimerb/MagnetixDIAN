package com.magnetixdian.application.erp;

import com.magnetixdian.application.ServicioAsientos;
import com.magnetixdian.application.ServicioAsientosPendientes;
import com.magnetixdian.application.ServicioTerceros;
import com.magnetixdian.domain.contabilidad.MapeoCuentasActivo;
import com.magnetixdian.domain.contabilidad.PlanCuentas;
import com.magnetixdian.domain.erp.evento.ActivoAdquiridoEvent;
import com.magnetixdian.domain.erp.evento.ActivoDadoBajaEvent;
import com.magnetixdian.domain.erp.evento.CobroClienteEvent;
import com.magnetixdian.domain.erp.evento.CompraRecibidaEvent;
import com.magnetixdian.domain.erp.evento.DepreciacionCalculadaEvent;
import com.magnetixdian.domain.erp.evento.MovimientoInventarioEvent;
import com.magnetixdian.domain.erp.evento.PagoProveedorEvent;
import com.magnetixdian.domain.erp.evento.VentaAprobadaEvent;
import com.magnetixdian.interfaces.dto.FacturaEmitidaEvent;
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
import java.util.Set;

@Component
public class ContabilizadorEventosErp {

    public static final String ORIGEN_FACTURA = "FACTURA";
    public static final String ORIGEN_COMPRA = "COMPRA";
    public static final String ORIGEN_PAGO = "PAGO";
    public static final String ORIGEN_COBRO = "COBRO";
    public static final String ORIGEN_DEPRECIACION = "DEPRECIACION";
    public static final String ORIGEN_ACTIVO = "ACTIVO";
    public static final String ORIGEN_PEDIDO = "PEDIDO";
    public static final String ORIGEN_INVENTARIO = "INVENTARIO";

    public static final String TIPO_VENTA = "VENTA";
    public static final String TIPO_COMPRA = "COMPRA";
    public static final String TIPO_PAGO = "PAGO";
    public static final String TIPO_COBRO = "COBRO";
    public static final String TIPO_DEPRECIACION = "DEPRECIACION";
    public static final String TIPO_ADQUISICION_ACTIVO = "ADQUISICION_ACTIVO";
    public static final String TIPO_BAJA_ACTIVO = "BAJA_ACTIVO";
    public static final String TIPO_INVENTARIO = "INVENTARIO";

    private static final Set<String> ESTADOS_RECHAZADOS = Set.of(
            "RECHAZADO", "RECHAZADA", "ANULADO", "ANULADA");
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final Logger log = LoggerFactory.getLogger(ContabilizadorEventosErp.class);

    private final ServicioAsientos servicioAsientos;
    private final ServicioAsientosPendientes pendientes;
    private final ServicioTerceros terceros;

    public ContabilizadorEventosErp(ServicioAsientos servicioAsientos) {
        this(servicioAsientos, null, null);
    }

    public ContabilizadorEventosErp(ServicioAsientos servicioAsientos, ServicioAsientosPendientes pendientes) {
        this(servicioAsientos, pendientes, null);
    }

    @Autowired
    public ContabilizadorEventosErp(ServicioAsientos servicioAsientos, ServicioAsientosPendientes pendientes,
                                    ServicioTerceros terceros) {
        this.servicioAsientos = servicioAsientos;
        this.pendientes = pendientes;
        this.terceros = terceros;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarFactura(FacturaEmitidaEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.facturaId() == null
                || rechazado(evento.estado())) {
            return;
        }
        BigDecimal subtotal = escala(evento.subtotal());
        BigDecimal impuestos = escala(evento.impuestos());
        BigDecimal retenciones = escala(evento.retenciones()).max(CERO);
        if (subtotal.add(impuestos).signum() == 0) {
            subtotal = escala(evento.total());
            impuestos = CERO;
        }
        BigDecimal neto = subtotal.add(impuestos).subtract(retenciones);
        if (neto.signum() <= 0) {
            return;
        }
        String numero = texto(evento.numeroCompleto(), String.valueOf(evento.facturaId()));
        String tercero = texto(evento.terceroDocumento(), "Tercero " + evento.facturaId());
        Long terceroId = evento.terceroId() != null
                ? evento.terceroId()
                : terceroId(evento.empresaId(), evento.terceroDocumento());
        LocalDate fecha = evento.fechaEmision() != null ? evento.fechaEmision() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = new ArrayList<>();
        lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.CLIENTES,
                "Factura " + numero + " - " + tercero, neto, CERO, null, terceroId, neto, "IVA"));
        lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.VENTAS,
                "Venta factura " + numero, CERO, subtotal, null, null, subtotal, null));
        if (impuestos.signum() > 0) {
            lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.IVA_GENERADO,
                    "IVA factura " + numero, CERO, impuestos, null, null, subtotal, "IVA"));
        }
        if (retenciones.signum() > 0) {
            lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.RETENCIONES,
                    "Retenciones factura " + numero, retenciones, CERO, null, terceroId, subtotal, "RETENCION"));
        }
        crearAsiento(evento.empresaId(), fecha, "Contabilización factura " + numero,
                TIPO_VENTA, ORIGEN_FACTURA, evento.facturaId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarCompra(CompraRecibidaEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.compraId() == null) {
            return;
        }
        BigDecimal subtotal = escala(evento.subtotal());
        BigDecimal impuestos = escala(evento.impuestos());
        BigDecimal retenciones = escala(evento.retenciones()).max(CERO);
        if (subtotal.add(impuestos).signum() == 0) {
            subtotal = escala(evento.total());
            impuestos = CERO;
        }
        BigDecimal bruto = subtotal.add(impuestos);
        BigDecimal neto = bruto.subtract(retenciones);
        if (bruto.signum() <= 0 || neto.signum() <= 0) {
            return;
        }
        String numero = texto(evento.numeroCompra(), String.valueOf(evento.compraId()));
        String proveedor = texto(evento.proveedorNombre(), "Proveedor " + evento.compraId());
        Long terceroId = terceroId(evento.empresaId(), evento.proveedorId());
        LocalDate fecha = evento.fecha() != null ? evento.fecha() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = new ArrayList<>();
        lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.COMPRAS,
                "Compra " + numero + " - " + proveedor, subtotal, CERO, null, null, subtotal, null));
        if (impuestos.signum() > 0) {
            lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.IVA_DESCONTABLE,
                    "IVA descontable compra " + numero, impuestos, CERO, null, null, subtotal, "IVA"));
        }
        lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.PROVEEDORES,
                "Proveedor compra " + numero, CERO, neto, null, terceroId, bruto, null));
        if (retenciones.signum() > 0) {
            lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.RETENCION_FUENTE,
                    "Retención compra " + numero, CERO, retenciones, null, null, bruto, "RETENCION"));
        }
        crearAsiento(evento.empresaId(), fecha, "Contabilización compra " + numero,
                TIPO_COMPRA, ORIGEN_COMPRA, evento.compraId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarPagoProveedor(PagoProveedorEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.pagoId() == null) {
            return;
        }
        BigDecimal valor = escala(evento.valor());
        if (valor.signum() <= 0) {
            return;
        }
        String proveedor = texto(evento.proveedorNombre(), "Proveedor " + evento.proveedorId());
        Long terceroId = terceroId(evento.empresaId(), evento.proveedorId());
        LocalDate fecha = evento.fecha() != null ? evento.fecha() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = List.of(
                new SolicitudLineaAsientoDto(PlanCuentas.PROVEEDORES,
                        "Pago proveedor " + proveedor, valor, CERO, null, terceroId, valor, null),
                new SolicitudLineaAsientoDto(PlanCuentas.CAJA,
                        "Pago proveedor " + proveedor, CERO, valor, null, null, valor, null));
        crearAsiento(evento.empresaId(), fecha, "Contabilización pago proveedor",
                TIPO_PAGO, ORIGEN_PAGO, evento.pagoId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarCobroCliente(CobroClienteEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.cobroId() == null) {
            return;
        }
        BigDecimal valor = escala(evento.valor());
        if (valor.signum() <= 0) {
            return;
        }
        String cliente = texto(evento.clienteNombre(), "Cliente " + evento.clienteId());
        Long terceroId = terceroId(evento.empresaId(), evento.clienteId());
        LocalDate fecha = evento.fecha() != null ? evento.fecha() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = List.of(
                new SolicitudLineaAsientoDto(PlanCuentas.CAJA,
                        "Cobro cliente " + cliente, valor, CERO, null, null, valor, null),
                new SolicitudLineaAsientoDto(PlanCuentas.CLIENTES,
                        "Cobro cliente " + cliente, CERO, valor, null, terceroId, valor, null));
        crearAsiento(evento.empresaId(), fecha, "Contabilización cobro cliente",
                TIPO_COBRO, ORIGEN_COBRO, evento.cobroId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarAdquisicionActivo(ActivoAdquiridoEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.activoId() == null) {
            return;
        }
        BigDecimal valor = escala(evento.valorAdquisicion());
        if (valor.signum() <= 0) {
            return;
        }
        String codigo = texto(evento.codigo(), String.valueOf(evento.activoId()));
        String nombre = texto(evento.nombre(), "Activo " + codigo);
        String cuentaActivo = MapeoCuentasActivo.cuenta(evento.categoria());
        LocalDate fecha = evento.fechaAlta() != null ? evento.fechaAlta() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = List.of(
                new SolicitudLineaAsientoDto(cuentaActivo,
                        "Adquisición activo " + codigo + " - " + nombre, valor, CERO, null, null, valor, null),
                new SolicitudLineaAsientoDto(PlanCuentas.PROVEEDORES,
                        "Proveedor adquisición activo " + codigo, CERO, valor, null, null, valor, null));
        crearAsiento(evento.empresaId(), fecha, "Contabilización adquisición activo " + codigo,
                TIPO_ADQUISICION_ACTIVO, ORIGEN_ACTIVO, evento.activoId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarBajaActivo(ActivoDadoBajaEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.activoId() == null) {
            return;
        }
        BigDecimal valorAdquisicion = escala(evento.valorAdquisicion());
        BigDecimal depreciacionAcumulada = escala(evento.depreciacionAcumulada()).max(CERO);
        BigDecimal valorLibros = escala(evento.valorLibros()).max(CERO);
        if (valorAdquisicion.signum() <= 0) {
            return;
        }
        String codigo = texto(evento.codigo(), String.valueOf(evento.activoId()));
        String cuentaActivo = MapeoCuentasActivo.cuenta(evento.categoria());
        LocalDate fecha = evento.fechaBaja() != null ? evento.fechaBaja() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = new ArrayList<>();
        if (depreciacionAcumulada.signum() > 0) {
            lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.DEPRECIACION_ACUMULADA,
                    "Depreciación acumulada activo dado de baja " + codigo, depreciacionAcumulada, CERO, null, null, valorAdquisicion, null));
        }
        if (valorLibros.signum() > 0) {
            lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.PERDIDA_RETIRO_ACTIVOS,
                    "Pérdida por baja activo " + codigo, valorLibros, CERO, null, null, valorAdquisicion, null));
        }
        lineas.add(new SolicitudLineaAsientoDto(cuentaActivo,
                "Baja activo " + codigo, CERO, valorAdquisicion, null, null, valorAdquisicion, null));
        crearAsiento(evento.empresaId(), fecha, "Contabilización baja activo " + codigo,
                TIPO_BAJA_ACTIVO, ORIGEN_ACTIVO, evento.activoId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarDepreciacion(DepreciacionCalculadaEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.depreciacionId() == null) {
            return;
        }
        BigDecimal valor = escala(evento.valor());
        if (valor.signum() <= 0) {
            return;
        }
        String codigoActivo = texto(evento.codigoActivo(), String.valueOf(evento.activoId()));
        String periodo = texto(evento.periodo(), "sin periodo");
        LocalDate fecha = evento.fecha() != null ? evento.fecha() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = List.of(
                new SolicitudLineaAsientoDto(PlanCuentas.GASTO_DEPRECIACION,
                        "Depreciación activo " + codigoActivo + " " + periodo, valor, CERO, null, null, valor, null),
                new SolicitudLineaAsientoDto(PlanCuentas.DEPRECIACION_ACUMULADA,
                        "Depreciación acumulada activo " + codigoActivo + " " + periodo, CERO, valor, null, null, valor, null));
        crearAsiento(evento.empresaId(), fecha, "Contabilización depreciación " + codigoActivo + " " + periodo,
                TIPO_DEPRECIACION, ORIGEN_DEPRECIACION, evento.depreciacionId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarVentaAprobada(VentaAprobadaEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.pedidoId() == null) {
            return;
        }
        BigDecimal subtotal = escala(evento.subtotal());
        BigDecimal impuestos = escala(evento.impuestos());
        if (subtotal.add(impuestos).signum() == 0) {
            subtotal = escala(evento.total());
            impuestos = CERO;
        }
        BigDecimal bruto = subtotal.add(impuestos);
        if (bruto.signum() <= 0) {
            return;
        }
        String numero = texto(evento.numero(), String.valueOf(evento.pedidoId()));
        String cliente = texto(evento.clienteNombre(), "Cliente " + texto(evento.clienteId(), ""));
        Long terceroId = terceroId(evento.empresaId(), evento.clienteId());
        LocalDate fecha = evento.fecha() != null ? evento.fecha() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas = new ArrayList<>();
        lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.CLIENTES,
                "Pedido " + numero + " - " + cliente, bruto, CERO, null, terceroId, subtotal, "IVA"));
        lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.VENTAS,
                "Venta pedido " + numero, CERO, subtotal, null, null, subtotal, null));
        if (impuestos.signum() > 0) {
            lineas.add(new SolicitudLineaAsientoDto(PlanCuentas.IVA_GENERADO,
                    "IVA pedido " + numero, CERO, impuestos, null, null, subtotal, "IVA"));
        }
        crearAsiento(evento.empresaId(), fecha, "Contabilización venta pedido " + numero,
                TIPO_VENTA, ORIGEN_PEDIDO, evento.pedidoId(), lineas);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void contabilizarMovimientoInventario(MovimientoInventarioEvent evento) {
        if (evento == null || evento.empresaId() == null || evento.movimientoId() == null) {
            return;
        }
        BigDecimal valor = valorInventario(evento);
        if (valor.signum() <= 0) {
            return;
        }
        String tipo = evento.tipoMovimiento() == null ? "" : evento.tipoMovimiento().trim().toUpperCase(Locale.ROOT);
        String producto = texto(evento.productoId(), String.valueOf(evento.movimientoId()));
        String detalle = texto(evento.descripcion(), producto);
        LocalDate fecha = evento.fecha() != null ? evento.fecha() : LocalDate.now();
        List<SolicitudLineaAsientoDto> lineas;
        if ("ENTRADA".equals(tipo)) {
            lineas = List.of(
                    new SolicitudLineaAsientoDto(PlanCuentas.INVENTARIO,
                            "Entrada inventario " + detalle, valor, CERO, null, null, valor, null),
                    new SolicitudLineaAsientoDto(PlanCuentas.COMPRAS,
                            "Entrada inventario " + detalle, CERO, valor, null, null, valor, null));
        } else if ("SALIDA".equals(tipo)) {
            lineas = List.of(
                    new SolicitudLineaAsientoDto(PlanCuentas.COSTO_VENTAS,
                            "Salida inventario " + detalle, valor, CERO, null, null, valor, null),
                    new SolicitudLineaAsientoDto(PlanCuentas.INVENTARIO,
                            "Salida inventario " + detalle, CERO, valor, null, null, valor, null));
        } else {
            return;
        }
        crearAsiento(evento.empresaId(), fecha, "Contabilización inventario " + tipo + " " + producto,
                TIPO_INVENTARIO, ORIGEN_INVENTARIO, evento.movimientoId(), lineas);
    }

    private static BigDecimal valorInventario(MovimientoInventarioEvent evento) {
        if (evento.valor() != null) {
            return escala(evento.valor());
        }
        if (evento.cantidad() == null || evento.costoUnitario() == null) {
            return CERO;
        }
        return escala(evento.cantidad().multiply(evento.costoUnitario()));
    }

    private void crearAsiento(Long empresaId, LocalDate fecha, String descripcion, String tipoEvento,
                              String origen, Long origenId, List<SolicitudLineaAsientoDto> lineas) {
        SolicitudAsientoDto solicitud = new SolicitudAsientoDto(
                fecha, descripcion, tipoEvento, lineas, origen, origenId);
        try {
            servicioAsientos.crear(empresaId, solicitud);
        } catch (RuntimeException ex) {
            log.warn("No se pudo contabilizar {} {}. Se programa reintento: {}",
                    origen, origenId, ex.getMessage());
            if (pendientes != null) {
                pendientes.registrar(empresaId, solicitud, ex.getMessage());
            }
        }
    }

    private Long terceroId(Long empresaId, String documento) {
        if (terceros == null) {
            return null;
        }
        return terceros.buscarIdPorDocumento(empresaId, documento).orElse(null);
    }

    private static boolean rechazado(String estado) {
        if (estado == null || estado.isBlank()) {
            return false;
        }
        return ESTADOS_RECHAZADOS.contains(estado.toUpperCase(Locale.ROOT));
    }

    private static BigDecimal escala(BigDecimal valor) {
        return valor == null ? CERO : valor.setScale(2, RoundingMode.HALF_UP);
    }

    private static String texto(String texto, String respaldo) {
        return texto == null || texto.isBlank() ? respaldo : texto;
    }
}
