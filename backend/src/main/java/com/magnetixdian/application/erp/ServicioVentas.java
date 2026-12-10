package com.magnetixdian.application.erp;

import com.magnetixdian.domain.erp.evento.VentaAprobadaEvent;
import com.magnetixdian.domain.erp.modelo.EstadoErp;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCotizacionJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCotizacionLineaJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCotizacionRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpLeadJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpLeadRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpOportunidadJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpOportunidadRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpOrdenVentaJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpOrdenVentaRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPedidoJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPedidoRepository;
import com.magnetixdian.interfaces.dto.erp.CotizacionDto;
import com.magnetixdian.interfaces.dto.erp.CotizacionLineaDto;
import com.magnetixdian.interfaces.dto.erp.CotizacionLineaRequestDto;
import com.magnetixdian.interfaces.dto.erp.CotizacionRequestDto;
import com.magnetixdian.interfaces.dto.erp.LeadDto;
import com.magnetixdian.interfaces.dto.erp.LeadRequestDto;
import com.magnetixdian.interfaces.dto.erp.OportunidadDto;
import com.magnetixdian.interfaces.dto.erp.OportunidadRequestDto;
import com.magnetixdian.interfaces.dto.erp.OrdenVentaDto;
import com.magnetixdian.interfaces.dto.erp.OrdenVentaRequestDto;
import com.magnetixdian.interfaces.dto.erp.OportunidadDto;
import com.magnetixdian.interfaces.dto.erp.OportunidadRequestDto;
import com.magnetixdian.interfaces.dto.erp.PedidoDto;
import com.magnetixdian.interfaces.dto.erp.PedidoRequestDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ServicioVentas {

    private final ErpOrdenVentaRepository ordenes;
    private final ErpPedidoRepository pedidos;
    private final ErpLeadRepository leads;
    private final ErpOportunidadRepository oportunidades;
    private final ErpCotizacionRepository cotizaciones;
    private final PublicadorEventosErp publicador;

    public ServicioVentas(ErpOrdenVentaRepository ordenes, ErpPedidoRepository pedidos,
                          ErpLeadRepository leads, ErpOportunidadRepository oportunidades,
                          ErpCotizacionRepository cotizaciones, PublicadorEventosErp publicador) {
        this.ordenes = ordenes;
        this.pedidos = pedidos;
        this.leads = leads;
        this.oportunidades = oportunidades;
        this.cotizaciones = cotizaciones;
        this.publicador = publicador;
    }

    public OrdenVentaDto crearOrden(Long empresaId, OrdenVentaRequestDto r) {
        validarMonto(r.total());
        ErpOrdenVentaJpa e = new ErpOrdenVentaJpa();
        e.setEmpresaId(empresaId);
        e.setNumero(requerido(r.numero(), "numero"));
        e.setClienteId(r.clienteId());
        e.setClienteNombre(r.clienteNombre());
        e.setFecha(r.fecha() == null ? LocalDate.now() : r.fecha());
        e.setEstado(EstadoErp.BORRADOR.name());
        e.setSubtotal(nvl(r.subtotal()));
        e.setImpuestos(nvl(r.impuestos()));
        e.setTotal(nvl(r.total()));
        e.setMoneda(r.moneda() == null || r.moneda().isBlank() ? "COP" : r.moneda().trim());
        e.setObservaciones(r.observaciones());
        return toDto(ordenes.save(e));
    }

    @Transactional(readOnly = true)
    public List<OrdenVentaDto> listarOrdenes(Long empresaId) {
        return ordenes.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::toDto).toList();
    }

    public PedidoDto crearPedido(Long empresaId, PedidoRequestDto r) {
        validarMonto(r.total());
        if (r.ordenVentaId() != null) {
            ordenes.findByIdAndEmpresaId(r.ordenVentaId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException("Orden de venta no encontrada"));
        }
        ErpPedidoJpa e = new ErpPedidoJpa();
        e.setEmpresaId(empresaId);
        e.setOrdenVentaId(r.ordenVentaId());
        e.setNumero(requerido(r.numero(), "numero"));
        e.setClienteId(r.clienteId());
        e.setClienteNombre(r.clienteNombre());
        e.setFecha(r.fecha() == null ? LocalDate.now() : r.fecha());
        e.setEstado(EstadoErp.BORRADOR.name());
        e.setSubtotal(nvl(r.subtotal()));
        e.setImpuestos(nvl(r.impuestos()));
        e.setTotal(nvl(r.total()));
        e.setObservaciones(r.observaciones());
        return toDto(pedidos.save(e));
    }

    @Transactional(readOnly = true)
    public List<PedidoDto> listarPedidos(Long empresaId) {
        return pedidos.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::toDto).toList();
    }

    public PedidoDto aprobarPedido(Long empresaId, Long pedidoId) {
        ErpPedidoJpa p = pedidos.findByIdAndEmpresaId(pedidoId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        if (EstadoErp.APROBADO.name().equals(p.getEstado())) {
            return toDto(p);
        }
        p.setEstado(EstadoErp.APROBADO.name());
        ErpPedidoJpa guardado = pedidos.save(p);
        publicador.publicar(new VentaAprobadaEvent(empresaId, guardado.getId(), guardado.getOrdenVentaId(),
                guardado.getNumero(), guardado.getClienteId(), guardado.getClienteNombre(),
                guardado.getFecha(), guardado.getSubtotal(), guardado.getImpuestos(), guardado.getTotal(),
                OffsetDateTime.now()));
        return toDto(guardado);
    }

    public PedidoDto vincularFacturaDian(Long empresaId, Long pedidoId, String facturaDianId) {
        if (pedidoId == null || facturaDianId == null || facturaDianId.isBlank()) {
            throw new IllegalArgumentException("El pedido y la factura DIAN son obligatorios.");
        }
        ErpPedidoJpa pedido = pedidos.findByIdAndEmpresaIdForUpdate(pedidoId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("El pedido no existe para la empresa."));
        if (!EstadoErp.APROBADO.name().equals(pedido.getEstado())) {
            throw new IllegalStateException("Solo se puede facturar un pedido aprobado.");
        }
        String actual = pedido.getFacturaDianId();
        if (actual != null && !actual.isBlank()) {
            if (actual.equals(facturaDianId)) {
                return toDto(pedido);
            }
            throw new IllegalStateException("El pedido ya está vinculado a otra factura DIAN.");
        }
        pedido.setFacturaDianId(facturaDianId);
        return toDto(pedidos.save(pedido));
    }

    private String requerido(String v, String campo) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException("Campo requerido: " + campo);
        return v.trim();
    }

    private void validarMonto(BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Total inválido");
    }

    private BigDecimal nvl(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    private OrdenVentaDto toDto(ErpOrdenVentaJpa e) {
        return new OrdenVentaDto(e.getId(), e.getEmpresaId(), e.getNumero(), e.getClienteId(), e.getClienteNombre(), e.getFecha(), e.getEstado(), e.getSubtotal(), e.getImpuestos(), e.getTotal(), e.getMoneda(), e.getObservaciones(), e.getCreatedAt(), e.getUpdatedAt());
    }

    private PedidoDto toDto(ErpPedidoJpa e) {
        return new PedidoDto(e.getId(), e.getEmpresaId(), e.getOrdenVentaId(), e.getNumero(), e.getClienteId(), e.getClienteNombre(), e.getFecha(), e.getEstado(), e.getSubtotal(), e.getImpuestos(), e.getTotal(), e.getFacturaDianId(), e.getObservaciones(), e.getCreatedAt(), e.getUpdatedAt());
    }

    // ===== LEADS =====
    public LeadDto crearLead(Long empresaId, LeadRequestDto r) {
        ErpLeadJpa e = new ErpLeadJpa();
        e.setEmpresaId(empresaId);
        e.setNumero(requerido(r.numero(), "numero"));
        e.setClienteId(r.clienteId());
        e.setClienteNombre(r.clienteNombre());
        e.setClienteEmail(r.clienteEmail());
        e.setClienteTelefono(r.clienteTelefono());
        e.setClienteDireccion(r.clienteDireccion());
        e.setFuente(r.fuente());
        e.setAsignadoA(r.asignadoA());
        e.setFechaEstimadaCierre(r.fechaEstimadaCierre());
        e.setObservaciones(r.observaciones());
        e.setFechaPrimerContacto(LocalDate.now());
        e.setFechaUltimoContacto(LocalDateTime.now());
        e.setEstado("NUEVO");
        return toDtoLead(leads.save(e));
    }

    @Transactional(readOnly = true)
    public List<LeadDto> listarLeads(Long empresaId) {
        return leads.findByEmpresaIdOrderByCreatedAtDescIdDesc(empresaId).stream().map(this::toDtoLead).toList();
    }

    public LeadDto actualizarLead(Long empresaId, Long leadId, LeadRequestDto r) {
        ErpLeadJpa lead = leads.findByIdAndEmpresaId(leadId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Lead no encontrado"));
        lead.setClienteNombre(r.clienteNombre());
        lead.setClienteEmail(r.clienteEmail());
        lead.setClienteTelefono(r.clienteTelefono());
        lead.setClienteDireccion(r.clienteDireccion());
        lead.setFuente(r.fuente());
        lead.setAsignadoA(r.asignadoA());
        lead.setFechaEstimadaCierre(r.fechaEstimadaCierre());
        lead.setObservaciones(r.observaciones());
        lead.setFechaUltimoContacto(LocalDateTime.now());
        return toDtoLead(leads.save(lead));
    }

    public LeadDto cambiarEstadoLead(Long empresaId, Long leadId, String nuevoEstado) {
        ErpLeadJpa lead = leads.findByIdAndEmpresaId(leadId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Lead no encontrado"));
        lead.setEstado(nuevoEstado);
        lead.setFechaUltimoContacto(LocalDateTime.now());
        return toDtoLead(leads.save(lead));
    }

    // ===== OPORTUNIDADES =====
    public OportunidadDto crearOportunidad(Long empresaId, OportunidadRequestDto r) {
        if (r.leadId() != null) {
            leads.findByIdAndEmpresaId(r.leadId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException("Lead no encontrado"));
        }
        ErpOportunidadJpa e = new ErpOportunidadJpa();
        e.setEmpresaId(empresaId);
        e.setNumero(requerido(r.numero(), "numero"));
        e.setLeadId(r.leadId());
        e.setClienteId(r.clienteId());
        e.setClienteNombre(r.clienteNombre());
        e.setNombre(r.nombre());
        e.setFechaEstimadaCierre(r.fechaEstimadaCierre());
        e.setValorEstimado(nvl(r.valorEstimado()));
        e.setProbabilidad(nvl(r.probabilidad()));
        e.setEtapa(r.etapa());
        e.setProductoInteres(r.productoInteres());
        e.setAsignadoA(r.asignadoA());
        e.setObservaciones(r.observaciones());
        e.setEstado("ABIERTA");
        return toDtoOportunidad(oportunidades.save(e));
    }

    @Transactional(readOnly = true)
    public List<OportunidadDto> listarOportunidades(Long empresaId) {
        return oportunidades.findByEmpresaIdOrderByCreatedAtDescIdDesc(empresaId).stream().map(this::toDtoOportunidad).toList();
    }

    public OportunidadDto actualizarOportunidad(Long empresaId, Long oportunidadId, OportunidadRequestDto r) {
        ErpOportunidadJpa op = oportunidades.findByIdAndEmpresaId(oportunidadId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Oportunidad no encontrada"));
        if (r.leadId() != null) {
            leads.findByIdAndEmpresaId(r.leadId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException("Lead no encontrado"));
        }
        op.setClienteId(r.clienteId());
        op.setClienteNombre(r.clienteNombre());
        op.setNombre(r.nombre());
        op.setFechaEstimadaCierre(r.fechaEstimadaCierre());
        op.setValorEstimado(nvl(r.valorEstimado()));
        op.setProbabilidad(nvl(r.probabilidad()));
        op.setEtapa(r.etapa());
        op.setProductoInteres(r.productoInteres());
        op.setAsignadoA(r.asignadoA());
        op.setObservaciones(r.observaciones());
        return toDtoOportunidad(oportunidades.save(op));
    }

    public OportunidadDto cambiarEstadoOportunidad(Long empresaId, Long oportunidadId, String nuevoEstado) {
        ErpOportunidadJpa op = oportunidades.findByIdAndEmpresaId(oportunidadId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Oportunidad no encontrada"));
        op.setEstado(nuevoEstado);
        if ("GANADA".equals(nuevoEstado) || "PERDIDA".equals(nuevoEstado)) {
            op.setFechaCierreReal(LocalDate.now());
        }
        return toDtoOportunidad(oportunidades.save(op));
    }

    // ===== COTIZACIONES =====
    public CotizacionDto crearCotizacion(Long empresaId, CotizacionRequestDto r) {
        if (r.oportunidadId() != null) {
            oportunidades.findByIdAndEmpresaId(r.oportunidadId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException("Oportunidad no encontrada"));
        }
        ErpCotizacionJpa e = new ErpCotizacionJpa();
        e.setEmpresaId(empresaId);
        e.setNumero(requerido(r.numero(), "numero"));
        e.setOportunidadId(r.oportunidadId());
        e.setClienteId(r.clienteId());
        e.setClienteNombre(r.clienteNombre());
        e.setFecha(r.fecha() == null ? LocalDate.now() : r.fecha());
        e.setFechaVencimiento(r.fechaVencimiento() == null ? LocalDate.now().plusDays(30) : r.fechaVencimiento());
        e.setMoneda(r.moneda() == null || r.moneda().isBlank() ? "COP" : r.moneda().trim());
        e.setAsignadoA(r.asignadoA());
        e.setObservaciones(r.observaciones());
        e.setEstado("BORRADOR");

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal impuestos = BigDecimal.ZERO;
        if (r.lineas() != null) {
            int lineaNum = 1;
            for (CotizacionLineaRequestDto l : r.lineas()) {
                BigDecimal precio = l.precioUnitario() != null ? l.precioUnitario() : BigDecimal.ZERO;
                BigDecimal cantidad = l.cantidad() != null ? l.cantidad() : BigDecimal.ZERO;
                BigDecimal descuento = l.descuentoPorcentaje() != null ? l.descuentoPorcentaje() : BigDecimal.ZERO;
                BigDecimal base = precio.multiply(cantidad);
                if (descuento.compareTo(BigDecimal.ZERO) > 0) {
                    base = base.subtract(base.multiply(descuento).divide(BigDecimal.valueOf(100)));
                }
                BigDecimal subtotalLinea = base;
                BigDecimal impuestoLinea = BigDecimal.ZERO;
                if (l.impuestoCodigo() != null && !l.impuestoCodigo().isBlank()) {
                    // Aquí se calcularía el impuesto según el código; simplificado:
                    impuestoLinea = subtotalLinea.multiply(BigDecimal.valueOf(0.19)); // 19% IVA
                }
                BigDecimal totalLinea = subtotalLinea.add(impuestoLinea);

                ErpCotizacionLineaJpa linea = new ErpCotizacionLineaJpa();
                linea.setNumeroLinea(lineaNum++);
                linea.setProductoId(l.productoId());
                linea.setProductoNombre(l.productoNombre());
                linea.setDescripcion(l.descripcion());
                linea.setCantidad(l.cantidad());
                linea.setPrecioUnitario(l.precioUnitario());
                linea.setDescuentoPorcentaje(l.descuentoPorcentaje());
                linea.setImpuestoCodigo(l.impuestoCodigo());
                linea.setSubtotal(subtotalLinea);
                linea.setImpuestos(impuestoLinea);
                linea.setTotal(subtotalLinea.add(impuestoLinea));
                e.agregarLinea(linea);

                subtotal = subtotal.add(subtotalLinea);
                impuestos = impuestos.add(impuestoLinea);
            }
        }
        e.setSubtotal(subtotal);
        e.setImpuestos(impuestos);
        e.setTotal(subtotal.add(impuestos));

        return toDtoCotizacion(cotizaciones.save(e));
    }

    @Transactional(readOnly = true)
    public List<CotizacionDto> listarCotizaciones(Long empresaId) {
        return cotizaciones.findByEmpresaIdOrderByCreatedAtDescIdDesc(empresaId).stream().map(this::toDtoCotizacion).toList();
    }

    public CotizacionDto actualizarCotizacion(Long empresaId, Long cotizacionId, CotizacionRequestDto r) {
        ErpCotizacionJpa cot = cotizaciones.findByIdAndEmpresaId(cotizacionId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Cotización no encontrada"));
        if (r.oportunidadId() != null) {
            oportunidades.findByIdAndEmpresaId(r.oportunidadId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException("Oportunidad no encontrada"));
        }
        cot.setClienteId(r.clienteId());
        cot.setClienteNombre(r.clienteNombre());
        cot.setFecha(r.fecha());
        cot.setFechaVencimiento(r.fechaVencimiento());
        cot.setMoneda(r.moneda());
        cot.setAsignadoA(r.asignadoA());
        cot.setObservaciones(r.observaciones());

        // Recalcular líneas
        cot.getLineas().clear();
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal impuestos = BigDecimal.ZERO;
        if (r.lineas() != null) {
            int lineaNum = 1;
            for (CotizacionLineaRequestDto l : r.lineas()) {
                BigDecimal precio = l.precioUnitario() != null ? l.precioUnitario() : BigDecimal.ZERO;
                BigDecimal cantidad = l.cantidad() != null ? l.cantidad() : BigDecimal.ZERO;
                BigDecimal descuento = l.descuentoPorcentaje() != null ? l.descuentoPorcentaje() : BigDecimal.ZERO;
                BigDecimal base = precio.multiply(cantidad);
                if (descuento.compareTo(BigDecimal.ZERO) > 0) {
                    base = base.subtract(base.multiply(descuento).divide(BigDecimal.valueOf(100)));
                }
                BigDecimal subtotalLinea = base;
                BigDecimal impuestoLinea = BigDecimal.ZERO;
                if (l.impuestoCodigo() != null && !l.impuestoCodigo().isBlank()) {
                    impuestoLinea = subtotalLinea.multiply(BigDecimal.valueOf(0.19));
                }
                BigDecimal totalLinea = subtotalLinea.add(impuestoLinea);

                ErpCotizacionLineaJpa linea = new ErpCotizacionLineaJpa();
                linea.setNumeroLinea(lineaNum++);
                linea.setProductoId(l.productoId());
                linea.setProductoNombre(l.productoNombre());
                linea.setDescripcion(l.descripcion());
                linea.setCantidad(l.cantidad());
                linea.setPrecioUnitario(l.precioUnitario());
                linea.setDescuentoPorcentaje(l.descuentoPorcentaje());
                linea.setImpuestoCodigo(l.impuestoCodigo());
                linea.setSubtotal(subtotalLinea);
                linea.setImpuestos(impuestoLinea);
                linea.setTotal(subtotalLinea.add(impuestoLinea));
                cot.agregarLinea(linea);

                subtotal = subtotal.add(subtotalLinea);
                impuestos = impuestos.add(impuestoLinea);
            }
        }
        cot.setSubtotal(subtotal);
        cot.setImpuestos(impuestos);
        cot.setTotal(subtotal.add(impuestos));

        return toDtoCotizacion(cotizaciones.save(cot));
    }

    public CotizacionDto cambiarEstadoCotizacion(Long empresaId, Long cotizacionId, String nuevoEstado) {
        ErpCotizacionJpa cot = cotizaciones.findByIdAndEmpresaId(cotizacionId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Cotización no encontrada"));
        cot.setEstado(nuevoEstado);
        return toDtoCotizacion(cotizaciones.save(cot));
    }

    // ===== MAPPERS =====
    private LeadDto toDtoLead(ErpLeadJpa e) {
        return new LeadDto(e.getId(), e.getEmpresaId(), e.getNumero(), e.getClienteId(), e.getClienteNombre(),
                e.getClienteEmail(), e.getClienteTelefono(), e.getClienteDireccion(), e.getEstado(),
                e.getFuente(), e.getAsignadoA(), e.getFechaEstimadaCierre(), e.getObservaciones(),
                e.getFechaPrimerContacto(), e.getFechaUltimoContacto(), e.getCreatedAt(), e.getUpdatedAt());
    }

    private OportunidadDto toDtoOportunidad(ErpOportunidadJpa e) {
        return new OportunidadDto(e.getId(), e.getEmpresaId(), e.getNumero(), e.getLeadId(),
                e.getClienteId(), e.getClienteNombre(), e.getNombre(), e.getEstado(),
                e.getFechaEstimadaCierre(), e.getValorEstimado(), e.getProbabilidad(),
                e.getEtapa(), e.getProductoInteres(), e.getAsignadoA(), e.getFechaCierreReal(),
                e.getMotivoPerdida(), e.getObservaciones(), e.getCreatedAt(), e.getUpdatedAt());
    }

    private CotizacionDto toDtoCotizacion(ErpCotizacionJpa e) {
        List<CotizacionLineaDto> lineasDto = e.getLineas().stream().map(l -> new CotizacionLineaDto(
                l.getId(), l.getCotizacion().getId(), l.getProductoId(), l.getProductoNombre(),
                l.getDescripcion(), l.getCantidad(), l.getPrecioUnitario(), l.getDescuentoPorcentaje(),
                l.getImpuestoCodigo(), l.getSubtotal(), l.getImpuestos(), l.getTotal())).toList();
        return new CotizacionDto(e.getId(), e.getEmpresaId(), e.getNumero(), e.getOportunidadId(),
                e.getClienteId(), e.getClienteNombre(), e.getFecha(), e.getFechaVencimiento(),
                e.getEstado(), e.getSubtotal(), e.getImpuestos(), e.getTotal(), e.getMoneda(),
                e.getAsignadoA(), e.getObservaciones(), lineasDto, e.getCreatedAt(), e.getUpdatedAt());
    }
}
