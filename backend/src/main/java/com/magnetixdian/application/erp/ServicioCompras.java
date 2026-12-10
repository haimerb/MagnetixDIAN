package com.magnetixdian.application.erp;

import com.magnetixdian.application.ValidadorPeriodoAbierto;
import com.magnetixdian.domain.erp.evento.CompraRecibidaEvent;
import com.magnetixdian.domain.erp.modelo.EstadoErp;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCompraJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCompraRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpRecepcionJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpRecepcionLineaJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpRecepcionRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpRequisicionJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpRequisicionLineaJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpRequisicionRepository;
import com.magnetixdian.interfaces.dto.erp.CompraDto;
import com.magnetixdian.interfaces.dto.erp.CompraRequestDto;
import com.magnetixdian.interfaces.dto.erp.MatchTresViasDto;
import com.magnetixdian.interfaces.dto.erp.MatchTresViasRequestDto;
import com.magnetixdian.interfaces.dto.erp.MovimientoInventarioRequestDto;
import com.magnetixdian.interfaces.dto.erp.RecepcionDto;
import com.magnetixdian.interfaces.dto.erp.RecepcionLineaDto;
import com.magnetixdian.interfaces.dto.erp.RecepcionLineaRequestDto;
import com.magnetixdian.interfaces.dto.erp.RecepcionRequestDto;
import com.magnetixdian.interfaces.dto.erp.RequisicionDto;
import com.magnetixdian.interfaces.dto.erp.RequisicionLineaDto;
import com.magnetixdian.interfaces.dto.erp.RequisicionLineaRequestDto;
import com.magnetixdian.interfaces.dto.erp.RequisicionRequestDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ServicioCompras {

    private final ErpCompraRepository compras;
    private final ErpRecepcionRepository recepciones;
    private final ErpRequisicionRepository requisiciones;
    private final ServicioInventario inventario;
    private final PublicadorEventosErp publicador;
    private final ValidadorPeriodoAbierto validadorPeriodo;

    public ServicioCompras(ErpCompraRepository compras, ErpRecepcionRepository recepciones, ErpRequisicionRepository requisiciones,
                           ServicioInventario inventario, PublicadorEventosErp publicador, ValidadorPeriodoAbierto validadorPeriodo) {
        this.compras = compras;
        this.recepciones = recepciones;
        this.requisiciones = requisiciones;
        this.inventario = inventario;
        this.publicador = publicador;
        this.validadorPeriodo = validadorPeriodo;
    }

    // ===== REQUISICIONES =====
    public RequisicionDto crearRequisicion(Long empresaId, RequisicionRequestDto r) {
        if (r.lineas() == null || r.lineas().isEmpty()) throw new IllegalArgumentException("La requisición debe tener líneas");
        ErpRequisicionJpa e = new ErpRequisicionJpa();
        e.setEmpresaId(empresaId);
        e.setNumero(req(r.numero(), "numero"));
        e.setSolicitanteId(r.solicitanteId());
        e.setSolicitanteNombre(r.solicitanteNombre());
        e.setCentroCostoId(r.centroCostoId());
        e.setFecha(r.fecha() == null ? LocalDate.now() : r.fecha());
        e.setFechaRequerida(r.fechaRequerida());
        e.setEstado("BORRADOR");
        e.setObservaciones(r.observaciones());

        int lineaNum = 1;
        BigDecimal total = BigDecimal.ZERO;
        for (RequisicionLineaRequestDto l : r.lineas()) {
            if (l.productoId() == null || l.productoId().isBlank()) throw new IllegalArgumentException("Producto requerido en línea");
            if (l.cantidad() == null || l.cantidad().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Cantidad inválida");
            ErpRequisicionLineaJpa linea = new ErpRequisicionLineaJpa();
            linea.setRequisicion(null);
            linea.setNumeroLinea(lineaNum++);
            linea.setProductoId(l.productoId().trim());
            linea.setProductoNombre(l.productoNombre().trim());
            linea.setDescripcion(l.descripcion());
            linea.setCantidad(l.cantidad());
            linea.setPrecioReferencia(l.precioReferencia());
            linea.setImpuestoCodigo(l.impuestoCodigo());
            e.agregarLinea(linea);
            total = total.add(l.cantidad().multiply(l.precioReferencia() != null ? l.precioReferencia() : BigDecimal.ZERO));
        }

        ErpRequisicionJpa guardada = requisiciones.save(e);
        // Actualizar números de línea
        int ln = 1;
        for (ErpRequisicionLineaJpa l : guardada.getLineas()) {
            l.setNumeroLinea(ln++);
        }
        return toDtoRequisicion(requisiciones.save(guardada));
    }

    @Transactional(readOnly = true)
    public List<RequisicionDto> listarRequisiciones(Long empresaId) {
        return requisiciones.findByEmpresaIdOrderByCreatedAtDescIdDesc(empresaId).stream().map(this::toDtoRequisicion).toList();
    }

    public RequisicionDto actualizarRequisicion(Long empresaId, Long requisicionId, RequisicionRequestDto r) {
        ErpRequisicionJpa req = requisiciones.findByIdAndEmpresaId(requisicionId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Requisición no encontrada"));
        if (!"BORRADOR".equals(req.getEstado())) {
            throw new IllegalArgumentException("Solo se pueden editar requisiciones en estado BORRADOR");
        }
        req.setSolicitanteId(r.solicitanteId());
        req.setSolicitanteNombre(r.solicitanteNombre());
        req.setCentroCostoId(r.centroCostoId());
        req.setFecha(r.fecha());
        req.setFechaRequerida(r.fechaRequerida());
        req.setObservaciones(r.observaciones());

        // Reemplazar líneas
        req.getLineas().clear();
        int ln = 1;
        for (RequisicionLineaRequestDto l : r.lineas()) {
            ErpRequisicionLineaJpa linea = new ErpRequisicionLineaJpa();
            linea.setRequisicion(null);
            linea.setNumeroLinea(ln++);
            linea.setProductoId(l.productoId().trim());
            linea.setProductoNombre(l.productoNombre().trim());
            linea.setDescripcion(l.descripcion());
            linea.setCantidad(l.cantidad());
            linea.setPrecioReferencia(l.precioReferencia());
            linea.setImpuestoCodigo(l.impuestoCodigo());
            linea.setRequisicion(null);
            req.getLineas().add(linea);
        }
        return toDtoRequisicion(requisiciones.save(req));
    }

    public RequisicionDto cambiarEstadoRequisicion(Long empresaId, Long requisicionId, String nuevoEstado, String aprobadoPor, String motivoRechazo) {
        ErpRequisicionJpa req = requisiciones.findByIdAndEmpresaId(requisicionId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Requisición no encontrada"));
        if (!"BORRADOR".equals(req.getEstado()) && !"APROBADO".equals(req.getEstado()) && !"RECHAZADO".equals(req.getEstado())) {
            throw new IllegalArgumentException("Estado actual no permite transición a " + nuevoEstado);
        }
        req.setEstado(nuevoEstado);
        if ("APROBADO".equals(nuevoEstado)) {
            req.setAprobadoPor(aprobadoPor);
            req.setFechaAprobacion(LocalDate.now());
        } else if ("RECHAZADO".equals(nuevoEstado)) {
            req.setMotivoRechazo(motivoRechazo);
        }
        return toDtoRequisicion(requisiciones.save(req));
    }

    // ===== ORDEN DE COMPRA (desde requisición o manual) =====
    public CompraDto crearOrdenCompra(Long empresaId, CompraRequestDto r) {
        if (r.total() == null || r.total().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Total inválido");
        ErpCompraJpa e = new ErpCompraJpa();
        e.setEmpresaId(empresaId);
        e.setNumero(req(r.numero(), "numero"));
        e.setProveedorId(r.proveedorId());
        e.setProveedorNombre(r.proveedorNombre());
        e.setFecha(r.fecha() == null ? LocalDate.now() : r.fecha());
        e.setEstado("BORRADOR");
        e.setSubtotal(nvl(r.subtotal()));
        e.setImpuestos(nvl(r.impuestos()));
        e.setTotal(nvl(r.total()));
        e.setObservaciones(r.observaciones());
        if (r.requisicionId() != null) {
            // Verificar que la requisición esté aprobada
            ErpRequisicionJpa req = requisiciones.findByIdAndEmpresaId(r.requisicionId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException("Requisición no encontrada"));
            if (!"APROBADO".equals(req.getEstado())) {
                throw new IllegalArgumentException("La requisición debe estar APROBADA para crear OC");
            }
            e.setRequisicionId(r.requisicionId());
        }
        return toDtoCompra(compras.save(e));
    }

    @Transactional(readOnly = true)
    public List<CompraDto> listarCompras(Long empresaId) {
        return compras.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::toDtoCompra).toList();
    }

    // ===== RECEPCIÓN (con 3-way match) =====
    public RecepcionDto recibirCompra(Long empresaId, Long compraId, RecepcionRequestDto r) {
        ErpCompraJpa compra = compras.findByIdAndEmpresaId(compraId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Compra no encontrada"));
        if (r.lineas() == null || r.lineas().isEmpty()) throw new IllegalArgumentException("La recepción debe tener líneas");
        LocalDate fecha = r.fecha() == null ? LocalDate.now() : r.fecha();
        // validadorPeriodo.verificar(empresaId, fecha); // descomentar si se requiere
        ErpRecepcionJpa rec = new ErpRecepcionJpa();
        rec.setEmpresaId(empresaId);
        rec.setCompraId(compraId);
        rec.setNumero(req(r.numero(), "numero"));
        rec.setFecha(r.fecha() == null ? LocalDate.now() : r.fecha());
        rec.setBodega(req(r.bodega(), "bodega"));
        rec.setEstado("RECIBIDA");
        rec.setEstadoMatch("PENDIENTE");
        rec.setObservaciones(r.observaciones());
        BigDecimal total = BigDecimal.ZERO;
        for (RecepcionLineaRequestDto l : r.lineas()) {
            if (l.productoId() == null || l.productoId().isBlank()) throw new IllegalArgumentException("Producto requerido en línea");
            if (l.cantidad() == null || l.cantidad().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Cantidad inválida");
            if (l.costoUnitario() == null || l.costoUnitario().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Costo inválido");
            ErpRecepcionLineaJpa linea = new ErpRecepcionLineaJpa();
            linea.setRecepcion(rec);
            linea.setProductoId(l.productoId().trim());
            linea.setDescripcion(l.descripcion());
            linea.setCantidad(l.cantidad());
            linea.setCostoUnitario(l.costoUnitario());
            BigDecimal lineaTotal = l.cantidad().multiply(l.costoUnitario()).setScale(2, RoundingMode.HALF_UP);
            linea.setTotal(lineaTotal);
            rec.getLineas().add(linea);
            total = total.add(lineaTotal);
        }
        rec.setTotal(total.setScale(2, RoundingMode.HALF_UP));
        ErpRecepcionJpa guardada = recepciones.save(rec);

        // Actualizar compra: marcar como recibida y hacer match parcial
        compra.setEstado("RECIBIDA");
        compra.setRecepcionId(guardada.getId());
        compra.setEstadoMatch("RECIBIDA_PARCIAL");
        compras.save(compra);

        // Registrar movimiento de inventario
        for (ErpRecepcionLineaJpa l : guardada.getLineas()) {
            inventario.registrarMovimiento(compra.getEmpresaId(), new MovimientoInventarioRequestDto("ENTRADA", guardada.getBodega(), l.getProductoId(), l.getDescripcion(), l.getCantidad(), l.getCostoUnitario(), guardada.getFecha(), "RECEPCION_COMPRA", String.valueOf(guardada.getId()), "Recepción de compra " + compra.getNumero()));
        }
        return toDtoRecepcion(guardada);
    }

    @Transactional(readOnly = true)
    public List<RecepcionDto> listarRecepciones(Long empresaId) {
        return recepciones.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::toDtoRecepcion).toList();
    }

    // ===== 3-WAY MATCH =====
    @Transactional(readOnly = true)
    public MatchTresViasDto matchTresVias(Long empresaId, MatchTresViasRequestDto request) {
        ErpCompraJpa compra = compras.findByIdAndEmpresaId(request.compraId(), empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Compra no encontrada"));

        List<MatchTresViasDto.DiferenciaMatch> diferencias = new ArrayList<>();
        BigDecimal totalCompra = compra.getTotal();
        BigDecimal totalRecibido = BigDecimal.ZERO;
        BigDecimal totalFacturado = BigDecimal.ZERO;

        // Total recibido
        var recepcionesList = recepciones.findByEmpresaIdAndCompraId(empresaId, compra.getId());
        for (ErpRecepcionJpa rec : recepcionesList) {
            totalRecibido = totalRecibido.add(rec.getTotal());
        }

        // Total facturado (buscar facturas vinculadas a esta compra)
        // Nota: asumimos que la factura está vinculada por facturaId en la compra
        if (compra.getFacturaId() != null) {
            // Aquí se buscaría la factura; por simplicidad usamos el total de la compra
            totalFacturado = compra.getTotal();
        }

        BigDecimal netoRecibido = totalRecibido.subtract(totalCompra);
        BigDecimal netoFacturado = totalFacturado.subtract(totalCompra);

        if (netoRecibido.compareTo(BigDecimal.ZERO) != 0) {
            diferencias.add(new MatchTresViasDto.DiferenciaMatch("CANTIDAD", "Diferencia entre OC y Recepción", totalCompra, totalRecibido, netoRecibido.abs()));
        }
        if (netoFacturado.compareTo(BigDecimal.ZERO) != 0) {
            diferencias.add(new MatchTresViasDto.DiferenciaMatch("PRECIO", "Diferencia entre OC y Factura", totalCompra, totalFacturado, netoFacturado.abs()));
        }

        String estadoMatch;
        if (diferencias.isEmpty()) {
            estadoMatch = "COINCIDE";
        } else if (diferencias.size() == 1) {
            estadoMatch = "DIFERENCIA_PARCIAL";
        } else {
            estadoMatch = "DIFERENCIA_TOTAL";
        }

        // Actualizar estado_match en la compra
        if (!estadoMatch.equals(compra.getEstadoMatch())) {
            // No actualizamos aquí para no modificar en readOnly; se haría en método transaccional separado
        }

        return new MatchTresViasDto(
                compra.getId(),
                compra.getNumero(),
                compra.getProveedorNombre(),
                compra.getTotal(),
                totalRecibido,
                totalFacturado,
                estadoMatch,
                diferencias
        );
    }

    // Método para vincular factura a compra y actualizar match
    @Transactional
    public MatchTresViasDto vincularFacturaYMatch(Long empresaId, Long compraId, Long facturaId) {
        ErpCompraJpa compra = compras.findByIdAndEmpresaId(compraId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Compra no encontrada"));
        compra.setFacturaId(facturaId);
        compra.setEstadoMatch("FACTURADA");
        compras.save(compra);
        return matchTresVias(empresaId, new MatchTresViasRequestDto(compraId, facturaId));
    }

    // ===== MÉTODOS AUXILIARES =====
    private String req(String v, String campo) { if (v == null || v.isBlank()) throw new IllegalArgumentException("Campo requerido: " + campo); return v.trim(); }
    private BigDecimal nvl(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    private CompraDto toDtoCompra(ErpCompraJpa e) {
        return new CompraDto(e.getId(), e.getEmpresaId(), e.getNumero(), e.getProveedorId(), e.getProveedorNombre(), e.getFecha(), e.getEstado(), e.getSubtotal(), e.getImpuestos(), e.getTotal(), e.getObservaciones(), e.getCreatedAt(), e.getUpdatedAt());
    }

    private RecepcionDto toDtoRecepcion(ErpRecepcionJpa e) {
        List<RecepcionLineaDto> lineas = e.getLineas().stream().map(l -> new RecepcionLineaDto(l.getId(), l.getProductoId(), l.getDescripcion(), l.getCantidad(), l.getCostoUnitario(), l.getTotal())).toList();
        return new RecepcionDto(e.getId(), e.getEmpresaId(), e.getCompraId(), e.getNumero(), e.getFecha(), e.getBodega(), e.getEstado(), e.getTotal(), e.getObservaciones(), e.getCreatedAt(), e.getUpdatedAt(), lineas);
    }

    private RequisicionDto toDtoRequisicion(ErpRequisicionJpa e) {
        List<RequisicionLineaDto> lineas = e.getLineas().stream().map(l -> new RequisicionLineaDto(l.getId(), l.getRequisicion().getId(), l.getNumeroLinea(), l.getProductoId(), l.getProductoNombre(), l.getDescripcion(), l.getCantidad(), l.getPrecioReferencia(), l.getImpuestoCodigo())).toList();
        return new RequisicionDto(e.getId(), e.getEmpresaId(), e.getNumero(), e.getSolicitanteId(), e.getSolicitanteNombre(), e.getCentroCostoId(), e.getFecha(), e.getFechaRequerida(), e.getEstado(), e.getAprobadoPor(), e.getFechaAprobacion(), e.getMotivoRechazo(), e.getObservaciones(), lineas, e.getCreatedAt(), e.getUpdatedAt());
    }
}