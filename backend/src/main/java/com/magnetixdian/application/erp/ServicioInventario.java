package com.magnetixdian.application.erp;

import com.magnetixdian.domain.erp.evento.MovimientoInventarioEvent;
import com.magnetixdian.domain.erp.modelo.EstadoErp;
import com.magnetixdian.domain.erp.modelo.TipoMovimientoInventario;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpBodegaJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpBodegaRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioMovimientoJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioMovimientoRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioSaldoJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioSaldoRepository;
import com.magnetixdian.interfaces.dto.erp.BodegaDto;
import com.magnetixdian.interfaces.dto.erp.BodegaRequestDto;
import com.magnetixdian.interfaces.dto.erp.ExistenciaInventarioDto;
import com.magnetixdian.interfaces.dto.erp.MovimientoInventarioDto;
import com.magnetixdian.interfaces.dto.erp.MovimientoInventarioRequestDto;
import com.magnetixdian.interfaces.dto.erp.TrasladoInventarioDto;
import com.magnetixdian.interfaces.dto.erp.TrasladoInventarioRequestDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@Transactional
public class ServicioInventario {

    private final ErpInventarioMovimientoRepository movimientos;
    private final ErpInventarioSaldoRepository saldos;
    private final ErpBodegaRepository bodegas;
    private final PublicadorEventosErp publicador;

    public ServicioInventario(ErpInventarioMovimientoRepository movimientos, ErpInventarioSaldoRepository saldos,
                              ErpBodegaRepository bodegas, PublicadorEventosErp publicador) {
        this.movimientos = movimientos;
        this.saldos = saldos;
        this.bodegas = bodegas;
        this.publicador = publicador;
    }

    public MovimientoInventarioDto registrarMovimiento(Long empresaId, MovimientoInventarioRequestDto request) {
        validar(request);
        TipoMovimientoInventario tipo = TipoMovimientoInventario.valueOf(request.tipo().trim().toUpperCase());
        BigDecimal cantidad = escalarCantidad(request.cantidad());
        BigDecimal costoUnitario = escalarCosto(request.costoUnitario() == null ? BigDecimal.ZERO : request.costoUnitario());
        ErpInventarioSaldoJpa saldo = saldos.findByEmpresaIdAndBodegaAndProductoId(empresaId, request.bodega(), request.productoId())
                .orElseGet(() -> nuevoSaldo(empresaId, request.bodega(), request.productoId()));
        BigDecimal existenciaAnterior = escalarCantidad(saldo.getExistencia());
        BigDecimal costoPromedioAnterior = escalarCosto(saldo.getCostoPromedio());
        BigDecimal existenciaNueva;
        BigDecimal costoPromedioNuevo;
        if (tipo == TipoMovimientoInventario.ENTRADA) {
            existenciaNueva = existenciaAnterior.add(cantidad);
            BigDecimal valorAnterior = existenciaAnterior.multiply(costoPromedioAnterior);
            BigDecimal valorEntrada = cantidad.multiply(costoUnitario);
            costoPromedioNuevo = existenciaNueva.signum() <= 0 ? BigDecimal.ZERO : valorAnterior.add(valorEntrada).divide(existenciaNueva, 4, RoundingMode.HALF_UP);
        } else {
            if (cantidad.compareTo(existenciaAnterior) > 0) {
                throw new IllegalArgumentException("Existencias insuficientes para la salida");
            }
            existenciaNueva = existenciaAnterior.subtract(cantidad);
            costoPromedioNuevo = costoPromedioAnterior;
            if (request.costoUnitario() == null || request.costoUnitario().compareTo(BigDecimal.ZERO) <= 0) {
                costoUnitario = costoPromedioAnterior;
            }
        }
        saldo.setExistencia(escalarCantidad(existenciaNueva));
        saldo.setCostoPromedio(escalarCosto(costoPromedioNuevo));
        saldo.setUpdatedAt(OffsetDateTime.now());
        saldos.save(saldo);

        ErpInventarioMovimientoJpa entidad = new ErpInventarioMovimientoJpa();
        entidad.setEmpresaId(empresaId);
        entidad.setTipo(tipo.name());
        entidad.setBodega(request.bodega().trim());
        entidad.setProductoId(request.productoId().trim());
        entidad.setDescripcion(request.descripcion());
        entidad.setCantidad(cantidad);
        entidad.setCostoUnitario(escalarCosto(costoUnitario));
        entidad.setCostoPromedio(escalarCosto(costoPromedioNuevo));
        entidad.setExistenciaAnterior(existenciaAnterior);
        entidad.setExistenciaNueva(escalarCantidad(existenciaNueva));
        entidad.setFecha(request.fecha() == null ? LocalDate.now() : request.fecha());
        entidad.setReferenciaTipo(request.referenciaTipo());
        entidad.setReferenciaId(request.referenciaId());
        entidad.setEstado(EstadoErp.REGISTRADO.name());
        entidad.setObservaciones(request.observaciones());
        ErpInventarioMovimientoJpa guardado = movimientos.save(entidad);
        BigDecimal valor = guardado.getCantidad().multiply(guardado.getCostoUnitario())
                .setScale(2, RoundingMode.HALF_UP);
        publicador.publicar(new MovimientoInventarioEvent(empresaId, guardado.getId(), guardado.getTipo(),
                guardado.getBodega(), guardado.getProductoId(), guardado.getDescripcion(),
                guardado.getCantidad(), guardado.getCostoUnitario(), valor, guardado.getFecha(),
                guardado.getReferenciaTipo(), guardado.getReferenciaId(), OffsetDateTime.now()));
        return toDto(guardado);
    }

    @Transactional
    public TrasladoInventarioDto trasladar(Long empresaId, TrasladoInventarioRequestDto request) {
        if (request == null) throw new IllegalArgumentException("Solicitud requerida");
        String origen = requerido(request.bodegaOrigen(), "bodega origen");
        String destino = requerido(request.bodegaDestino(), "bodega destino");
        if (origen.equalsIgnoreCase(destino)) throw new IllegalArgumentException("Las bodegas deben ser diferentes");
        String productoId = requerido(request.productoId(), "producto");
        if (request.cantidad() == null || request.cantidad().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Cantidad debe ser mayor a cero");
        }
        ErpInventarioSaldoJpa saldoOrigen = saldos.findByEmpresaIdAndBodegaAndProductoId(empresaId, origen, productoId)
                .orElseThrow(() -> new IllegalArgumentException("No hay existencias en la bodega origen"));
        BigDecimal costoPromedio = escalarCosto(saldoOrigen.getCostoPromedio());
        LocalDate fecha = request.fecha() == null ? LocalDate.now() : request.fecha();
        String descripcion = request.descripcion();
        String observaciones = request.observaciones();

        MovimientoInventarioDto salida = registrarMovimiento(empresaId, new MovimientoInventarioRequestDto(
                TipoMovimientoInventario.SALIDA.name(), origen, productoId, descripcion, request.cantidad(),
                costoPromedio, fecha, "TRASLADO", null, observaciones));
        MovimientoInventarioDto entrada = registrarMovimiento(empresaId, new MovimientoInventarioRequestDto(
                TipoMovimientoInventario.ENTRADA.name(), destino, productoId, descripcion, request.cantidad(),
                costoPromedio, fecha, "TRASLADO", String.valueOf(salida.id()), observaciones));
        return new TrasladoInventarioDto(salida, entrada);
    }

    @Transactional(readOnly = true)
    public List<MovimientoInventarioDto> listarMovimientos(Long empresaId, String bodega) {
        List<ErpInventarioMovimientoJpa> lista = bodega == null || bodega.isBlank()
                ? movimientos.findByEmpresaIdOrderByFechaDescIdDesc(empresaId)
                : movimientos.findByEmpresaIdAndBodegaOrderByFechaDescIdDesc(empresaId, bodega.trim());
        return lista.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ExistenciaInventarioDto> listarExistencias(Long empresaId, String bodega) {
        List<ErpInventarioSaldoJpa> lista = bodega == null || bodega.isBlank()
                ? saldos.findByEmpresaIdOrderByBodegaAscProductoIdAsc(empresaId)
                : saldos.findByEmpresaIdAndBodegaOrderByProductoIdAsc(empresaId, bodega.trim());
        return lista.stream().map(s -> new ExistenciaInventarioDto(s.getEmpresaId(), s.getBodega(), s.getProductoId(), s.getExistencia(), s.getCostoPromedio(), s.getUpdatedAt())).toList();
    }

    private void validar(MovimientoInventarioRequestDto request) {
        if (request == null) throw new IllegalArgumentException("Solicitud requerida");
        if (request.tipo() == null || request.tipo().isBlank()) throw new IllegalArgumentException("Tipo de movimiento requerido");
        try { TipoMovimientoInventario.valueOf(request.tipo().trim().toUpperCase()); }
        catch (Exception ex) { throw new IllegalArgumentException("Tipo de movimiento inválido"); }
        if (request.bodega() == null || request.bodega().isBlank()) throw new IllegalArgumentException("Bodega requerida");
        if (request.productoId() == null || request.productoId().isBlank()) throw new IllegalArgumentException("Producto requerido");
        if (request.cantidad() == null || request.cantidad().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Cantidad debe ser mayor a cero");
        if ("ENTRADA".equalsIgnoreCase(request.tipo()) && (request.costoUnitario() == null || request.costoUnitario().compareTo(BigDecimal.ZERO) < 0)) {
            throw new IllegalArgumentException("Costo unitario inválido");
        }
    }

    private String requerido(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException("Campo requerido: " + campo);
        return valor.trim();
    }

    private ErpInventarioSaldoJpa nuevoSaldo(Long empresaId, String bodega, String productoId) {
        ErpInventarioSaldoJpa saldo = new ErpInventarioSaldoJpa();
        saldo.setEmpresaId(empresaId);
        saldo.setBodega(bodega.trim());
        saldo.setProductoId(productoId.trim());
        saldo.setExistencia(BigDecimal.ZERO);
        saldo.setCostoPromedio(BigDecimal.ZERO);
        return saldo;
    }

    private MovimientoInventarioDto toDto(ErpInventarioMovimientoJpa e) {
        return new MovimientoInventarioDto(e.getId(), e.getEmpresaId(), e.getTipo(), e.getBodega(), e.getProductoId(), e.getDescripcion(), e.getCantidad(), e.getCostoUnitario(), e.getCostoPromedio(), e.getExistenciaAnterior(), e.getExistenciaNueva(), e.getFecha(), e.getReferenciaTipo(), e.getReferenciaId(), e.getEstado(), e.getObservaciones(), e.getCreatedAt());
    }

<<<<<<< HEAD
=======
    // ===== BODEGAS =====
    public BodegaDto crearBodega(Long empresaId, BodegaRequestDto r) {
        ErpBodegaJpa e = new ErpBodegaJpa();
        e.setEmpresaId(empresaId);
        e.setCodigo(req(r.codigo(), "codigo"));
        e.setNombre(req(r.nombre(), "nombre"));
        e.setDireccion(r.direccion());
        e.setResponsableId(r.responsableId());
        e.setResponsableNombre(r.responsableNombre());
        e.setActiva(r.activa() == null || r.activa());
        e.setEsPrincipal(r.esPrincipal() != null && r.esPrincipal());
        e.setObservaciones(r.observaciones());
        return toDtoBodega(bodegas.save(e));
    }

    @Transactional(readOnly = true)
    public List<BodegaDto> listarBodegas(Long empresaId) {
        return bodegas.findByEmpresaIdOrderByCreatedAtDescIdDesc(empresaId).stream().map(this::toDtoBodega).toList();
    }

    @Transactional(readOnly = true)
    public List<BodegaDto> listarBodegasActivas(Long empresaId) {
        return bodegas.findByEmpresaIdAndActiva(empresaId, true).stream().map(this::toDtoBodega).toList();
    }

    public BodegaDto actualizarBodega(Long empresaId, Long bodegaId, BodegaRequestDto r) {
        ErpBodegaJpa b = bodegas.findByIdAndEmpresaId(bodegaId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Bodega no encontrada"));
        b.setNombre(r.nombre());
        b.setDireccion(r.direccion());
        b.setResponsableId(r.responsableId());
        b.setResponsableNombre(r.responsableNombre());
        b.setActiva(r.activa() == null || r.activa());
        b.setEsPrincipal(r.esPrincipal() != null && r.esPrincipal());
        b.setObservaciones(r.observaciones());
        return toDtoBodega(bodegas.save(b));
    }

    public BodegaDto cambiarEstadoBodega(Long empresaId, Long bodegaId, Boolean activa) {
        ErpBodegaJpa b = bodegas.findByIdAndEmpresaId(bodegaId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Bodega no encontrada"));
        b.setActiva(activa);
        return toDtoBodega(bodegas.save(b));
    }

    private BodegaDto toDtoBodega(ErpBodegaJpa e) {
        return new BodegaDto(e.getId(), e.getEmpresaId(), e.getCodigo(), e.getNombre(), e.getDireccion(),
                e.getResponsableId(), e.getResponsableNombre(), e.getActiva(), e.getEsPrincipal(),
                e.getObservaciones(), e.getCreatedAt(), e.getUpdatedAt());
    }

    private String req(String v, String campo) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException("Campo requerido: " + campo);
        return v.trim();
    }

    private BigDecimal escalarCantidad(BigDecimal v) { return v.setScale(4, RoundingMode.HALF_UP); }
    private BigDecimal escalarCosto(BigDecimal v) { return v.setScale(4, RoundingMode.HALF_UP); }
}
