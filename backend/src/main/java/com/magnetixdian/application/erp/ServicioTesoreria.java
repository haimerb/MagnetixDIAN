package com.magnetixdian.application.erp;

import com.magnetixdian.application.ValidadorPeriodoAbierto;
import com.magnetixdian.domain.erp.evento.CobroClienteEvent;
import com.magnetixdian.domain.erp.evento.PagoProveedorEvent;
import com.magnetixdian.domain.erp.modelo.EstadoErp;
import com.magnetixdian.domain.erp.modelo.TipoMovimientoTesoreria;
import com.magnetixdian.application.ServicioArApAging;
import com.magnetixdian.application.ServicioPagosArAp;
import com.magnetixdian.infrastructure.integracion.erp.persistence.*;
import com.magnetixdian.interfaces.dto.erp.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ServicioTesoreria {

    private final ErpCuentaBancariaRepository cuentas;
    private final ErpMovimientoTesoreriaRepository movimientos;
    private final ErpPagoProveedorRepository pagos;
    private final ErpCobroClienteRepository cobros;
    private final ErpConciliacionBancariaRepository conciliaciones;
    private final ErpMovimientoRecurrenteRepository movimientosRecurrentes;
    private final PublicadorEventosErp publicador;
    private final ValidadorPeriodoAbierto validadorPeriodo;
    private final ServicioArApAging servicioArApAging;
    private final ServicioPagosArAp servicioPagosArAp;

    public ServicioTesoreria(ErpCuentaBancariaRepository cuentas, ErpMovimientoTesoreriaRepository movimientos,
                             ErpPagoProveedorRepository pagos, ErpCobroClienteRepository cobros,
                             ErpConciliacionBancariaRepository conciliaciones,
                             ErpMovimientoRecurrenteRepository movimientosRecurrentes,
                             PublicadorEventosErp publicador, ValidadorPeriodoAbierto validadorPeriodo,
                             ServicioArApAging servicioArApAging, ServicioPagosArAp servicioPagosArAp) {
        this.cuentas = cuentas;
        this.movimientos = movimientos;
        this.pagos = pagos;
        this.cobros = cobros;
        this.conciliaciones = conciliaciones;
        this.movimientosRecurrentes = movimientosRecurrentes;
        this.publicador = publicador;
        this.validadorPeriodo = validadorPeriodo;
        this.servicioArApAging = servicioArApAging;
        this.servicioPagosArAp = servicioPagosArAp;
    }

    public CuentaBancariaDto crearCuenta(Long empresaId, CuentaBancariaRequestDto r) {
        if (r.banco() == null || r.banco().isBlank()) throw new IllegalArgumentException("Banco requerido");
        if (r.numeroCuenta() == null || r.numeroCuenta().isBlank()) throw new IllegalArgumentException("Número de cuenta requerido");
        ErpCuentaBancariaJpa e = new ErpCuentaBancariaJpa();
        e.setEmpresaId(empresaId);
        e.setBanco(r.banco().trim());
        e.setNumeroCuenta(r.numeroCuenta().trim());
        e.setTipoCuenta(r.tipoCuenta() == null || r.tipoCuenta().isBlank() ? "CORRIENTE" : r.tipoCuenta().trim());
        e.setMoneda(r.moneda() == null || r.moneda().isBlank() ? "COP" : r.moneda().trim());
        e.setSaldo(nvl(r.saldoInicial()));
        e.setActiva(r.activa() == null || r.activa());
        e.setEstado(e.isActiva() ? EstadoErp.ACTIVO.name() : EstadoErp.ANULADO.name());
        return toDto(cuentas.save(e));
    }

    @Transactional(readOnly = true)
    public List<CuentaBancariaDto> listarCuentas(Long empresaId) {
        return cuentas.findByEmpresaIdOrderByBancoAscNumeroCuentaAsc(empresaId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoTesoreriaDto> listarMovimientos(Long empresaId) {
        return movimientos.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::toDto).toList();
    }

    public PagoProveedorDto registrarPagoProveedor(Long empresaId, PagoProveedorRequestDto r) {
        ErpCuentaBancariaJpa cuenta = cuentaActiva(empresaId, r.cuentaBancariaId());
        BigDecimal valor = monto(r.valor());
        LocalDate fecha = r.fecha() == null ? LocalDate.now() : r.fecha();
        validadorPeriodo.verificar(empresaId, fecha);
        if (cuenta.getSaldo().compareTo(valor) < 0) throw new IllegalArgumentException("Saldo insuficiente en la cuenta bancaria");
        BigDecimal saldoAnterior = cuenta.getSaldo();
        BigDecimal saldoNuevo = saldoAnterior.subtract(valor);
        cuenta.setSaldo(saldoNuevo);
        cuentas.save(cuenta);
        ErpPagoProveedorJpa e = new ErpPagoProveedorJpa();
        e.setEmpresaId(empresaId);
        e.setCompraId(r.compraId());
        e.setCuentaBancariaId(cuenta.getId());
        e.setProveedorId(r.proveedorId());
        e.setProveedorNombre(r.proveedorNombre());
        e.setFecha(fecha);
        e.setValor(valor);
        e.setMedioPago(r.medioPago());
        e.setReferencia(r.referencia());
        e.setEstado(EstadoErp.REGISTRADO.name());
        e.setObservaciones(r.observaciones());
        ErpPagoProveedorJpa guardado = pagos.save(e);
        guardarMovimiento(empresaId, cuenta.getId(), TipoMovimientoTesoreria.EGRESO, guardado.getFecha(), valor, saldoAnterior, saldoNuevo, "PAGO_PROVEEDOR", String.valueOf(guardado.getId()), "Pago proveedor " + nvlStr(guardado.getProveedorNombre()));
        publicador.publicar(new PagoProveedorEvent(empresaId, guardado.getId(), guardado.getCompraId(), guardado.getCuentaBancariaId(), guardado.getProveedorId(), guardado.getProveedorNombre(), guardado.getFecha(), guardado.getValor(), guardado.getReferencia(), OffsetDateTime.now()));
        return toDto(guardado);
    }

    @Transactional(readOnly = true)
    public List<PagoProveedorDto> listarPagosProveedor(Long empresaId) {
        return pagos.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::toDto).toList();
    }

    public CobroClienteDto registrarCobroCliente(Long empresaId, CobroClienteRequestDto r) {
        ErpCuentaBancariaJpa cuenta = cuentaActiva(empresaId, r.cuentaBancariaId());
        BigDecimal valor = monto(r.valor());
        LocalDate fecha = r.fecha() == null ? LocalDate.now() : r.fecha();
        validadorPeriodo.verificar(empresaId, fecha);
        BigDecimal saldoAnterior = cuenta.getSaldo();
        BigDecimal saldoNuevo = saldoAnterior.add(valor);
        cuenta.setSaldo(saldoNuevo);
        cuentas.save(cuenta);
        ErpCobroClienteJpa e = new ErpCobroClienteJpa();
        e.setEmpresaId(empresaId);
        e.setPedidoId(r.pedidoId());
        e.setCuentaBancariaId(cuenta.getId());
        e.setClienteId(r.clienteId());
        e.setClienteNombre(r.clienteNombre());
        e.setFecha(fecha);
        e.setValor(valor);
        e.setMedioPago(r.medioPago());
        e.setReferencia(r.referencia());
        e.setEstado(EstadoErp.REGISTRADO.name());
        e.setObservaciones(r.observaciones());
        ErpCobroClienteJpa guardado = cobros.save(e);
        guardarMovimiento(empresaId, cuenta.getId(), TipoMovimientoTesoreria.INGRESO, guardado.getFecha(), valor, saldoAnterior, saldoNuevo, "COBRO_CLIENTE", String.valueOf(guardado.getId()), "Cobro cliente " + nvlStr(guardado.getClienteNombre()));
        publicador.publicar(new CobroClienteEvent(empresaId, guardado.getId(), guardado.getPedidoId(), guardado.getCuentaBancariaId(), guardado.getClienteId(), guardado.getClienteNombre(), guardado.getFecha(), guardado.getValor(), guardado.getReferencia(), OffsetDateTime.now()));
        return toDto(guardado);
    }

    @Transactional(readOnly = true)
    public List<CobroClienteDto> listarCobrosCliente(Long empresaId) {
        return cobros.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::toDto).toList();
    }

    private void guardarMovimiento(Long empresaId, Long cuentaId, TipoMovimientoTesoreria tipo, LocalDate fecha, BigDecimal valor, BigDecimal saldoAnterior, BigDecimal saldoNuevo, String refTipo, String refId, String descripcion) {
        ErpMovimientoTesoreriaJpa m = new ErpMovimientoTesoreriaJpa();
        m.setEmpresaId(empresaId);
        m.setCuentaBancariaId(cuentaId);
        m.setTipo(tipo.name());
        m.setFecha(fecha);
        m.setValor(valor);
        m.setSaldoAnterior(saldoAnterior);
        m.setSaldoNuevo(saldoNuevo);
        m.setReferenciaTipo(refTipo);
        m.setReferenciaId(refId);
        m.setEstado(EstadoErp.REGISTRADO.name());
        m.setDescripcion(descripcion);
        movimientos.save(m);
    }

    private ErpCuentaBancariaJpa cuentaActiva(Long empresaId, Long cuentaId) {
        if (cuentaId == null) throw new IllegalArgumentException("Cuenta bancaria requerida");
        ErpCuentaBancariaJpa cuenta = cuentas.findByIdAndEmpresaId(cuentaId, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta bancaria no encontrada"));
        if (!cuenta.isActiva()) throw new IllegalArgumentException("La cuenta bancaria no está activa");
        return cuenta;
    }

    // ===== PROYECCIÓN DE CAJA =====
    @Transactional(readOnly = true)
    public ProyeccionCajaDto proyeccionCaja(Long empresaId, int diasHorizonte) {
        LocalDate fechaBase = LocalDate.now();
        LocalDate fechaHasta = fechaBase.plusDays(diasHorizonte);

        BigDecimal saldoActual = cuentas.findByEmpresaIdOrderByBancoAscNumeroCuentaAsc(empresaId).stream()
                .filter(e -> e.isActiva())
                .map(ErpCuentaBancariaJpa::getSaldo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<ProyeccionCajaDto.PeriodoProyeccion> periodos = new ArrayList<>();
        int[] hitos = {30, 60, 90};
        int inicio = 0;

        for (int hito : hitos) {
            if (hito > diasHorizonte) break;
            LocalDate desde = fechaBase.plusDays(inicio);
            LocalDate hasta = fechaBase.plusDays(hito);
            if (hasta.isAfter(fechaHasta)) hasta = fechaHasta;

            ProyeccionCajaDto.PeriodoProyeccion periodo = calcularPeriodo(empresaId, desde, hasta, saldoActual);
            periodos.add(periodo);
            saldoActual = periodo.saldoProyectado();
            inicio = hito;
        }

        return new ProyeccionCajaDto(fechaBase, fechaBase.plusDays(diasHorizonte),
                cuentas.findByEmpresaIdOrderByBancoAscNumeroCuentaAsc(empresaId).stream()
                        .filter(e -> e.isActiva())
                        .map(ErpCuentaBancariaJpa::getSaldo)
                        .reduce(BigDecimal.ZERO, BigDecimal::add),
                periodos);
    }

    private ProyeccionCajaDto.PeriodoProyeccion calcularPeriodo(Long empresaId, LocalDate desde, LocalDate hasta, BigDecimal saldoInicial) {
        BigDecimal entradas = BigDecimal.ZERO;
        BigDecimal salidas = BigDecimal.ZERO;
        List<ProyeccionCajaDto.LineaProyeccion> lineas = new ArrayList<>();

        var aging = servicioArApAging.arApAging(empresaId);
        for (var linea : aging.ar()) {
            if (linea.fechaVencimiento() != null && !linea.fechaVencimiento().isBefore(desde) && !linea.fechaVencimiento().isAfter(hasta)) {
                BigDecimal valor = linea.saldoPendiente();
                entradas = entradas.add(valor);
                lineas.add(new ProyeccionCajaDto.LineaProyeccion(
                        "COBRO_ESPERADO",
                        "Cobro factura " + linea.numero(),
                        linea.terceroNombre(),
                        linea.fechaVencimiento(),
                        valor,
                        "PENDIENTE"
                ));
            }
        }

        List<ErpCobroClienteJpa> cobrosPeriodo = cobros.findByEmpresaIdAndFechaBetween(empresaId, desde, hasta);
        for (ErpCobroClienteJpa cobro : cobrosPeriodo) {
            if ("REGISTRADO".equals(cobro.getEstado()) || "CONCILIADO".equals(cobro.getEstado())) {
                BigDecimal valor = cobro.getValor();
                entradas = entradas.add(valor);
                lineas.add(new ProyeccionCajaDto.LineaProyeccion(
                        "COBRO_REGISTRADO",
                        "Cobro cliente " + cobro.getClienteNombre(),
                        cobro.getReferencia(),
                        cobro.getFecha(),
                        valor,
                        cobro.getEstado()
                ));
            }
        }

        for (var linea : aging.ap()) {
            if (linea.fechaVencimiento() != null && !linea.fechaVencimiento().isBefore(desde) && !linea.fechaVencimiento().isAfter(hasta)) {
                BigDecimal valor = linea.saldoPendiente();
                salidas = salidas.add(valor);
                lineas.add(new ProyeccionCajaDto.LineaProyeccion(
                        "PAGO_ESPERADO",
                        "Pago factura " + linea.numero(),
                        linea.terceroNombre(),
                        linea.fechaVencimiento(),
                        valor,
                        "PENDIENTE"
                ));
            }
        }

        List<ErpPagoProveedorJpa> pagosPeriodo = pagos.findByEmpresaIdAndFechaBetween(empresaId, desde, hasta);
        for (ErpPagoProveedorJpa pago : pagosPeriodo) {
            if ("REGISTRADO".equals(pago.getEstado()) || "CONCILIADO".equals(pago.getEstado())) {
                BigDecimal valor = pago.getValor();
                salidas = salidas.add(valor);
                lineas.add(new ProyeccionCajaDto.LineaProyeccion(
                        "PAGO_REGISTRADO",
                        "Pago proveedor " + pago.getProveedorNombre(),
                        pago.getReferencia(),
                        pago.getFecha(),
                        valor,
                        pago.getEstado()
                ));
            }
        }

        List<ErpMovimientoRecurrenteJpa> recurrentes = movimientosRecurrentes.findByEmpresaIdAndActivoAndFechaProximaLessThanEqual(empresaId, true, LocalDate.now().plusDays(30));
        for (ErpMovimientoRecurrenteJpa rec : recurrentes) {
            if (rec.getFechaProxima().isBefore(desde) || rec.getFechaProxima().isAfter(hasta)) continue;
            BigDecimal valor = rec.getValor();
            if ("EGRESO".equalsIgnoreCase(rec.getTipo())) {
                lineas.add(new ProyeccionCajaDto.LineaProyeccion(
                        "PAGO_RECURRENTE",
                        "Pago recurrente: " + rec.getDescripcion(),
                        rec.getReferenciaTipo(),
                        rec.getFechaProxima(),
                        valor,
                        "PENDIENTE"
                ));
                salidas = salidas.add(valor);
            } else {
                lineas.add(new ProyeccionCajaDto.LineaProyeccion(
                        "INGRESO_RECURRENTE",
                        "Ingreso recurrente: " + rec.getDescripcion(),
                        rec.getReferenciaTipo(),
                        rec.getFechaProxima(),
                        valor,
                        "PENDIENTE"
                ));
                entradas = entradas.add(valor);
            }
        }

        BigDecimal netoPeriodo = entradas.subtract(salidas);
        BigDecimal saldoProyectado = lineas.isEmpty() ? BigDecimal.ZERO : lineas.stream()
                .map(l -> l.valor())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ProyeccionCajaDto.PeriodoProyeccion(
                "D+" + desde.getDayOfMonth() + " a D+" + hasta.getDayOfMonth(),
                desde, hasta, entradas, salidas, netoPeriodo,
                lineas.isEmpty() ? BigDecimal.ZERO : lineas.get(lineas.size() - 1).valor(),
                lineas
        );
    }

    // ===== CONCILIACIÓN BANCARIA =====
    @Transactional
    public ConciliacionBancariaDto conciliarBancaria(Long empresaId, ConciliacionBancariaRequestDto request) {
        ErpCuentaBancariaJpa cuenta = cuentas.findByIdAndEmpresaId(request.cuentaBancariaId(), empresaId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta bancaria no encontrada"));

        ErpConciliacionBancariaJpa conciliacion = new ErpConciliacionBancariaJpa();
        conciliacion.setEmpresaId(empresaId);
        conciliacion.setCuentaBancariaId(request.cuentaBancariaId());
        conciliacion.setFecha(request.fecha());
        conciliacion.setSaldoBanco(request.saldoBanco());
        conciliacion.setSaldoLibro(request.saldoLibro());
        conciliacion.setDiferencia(request.saldoBanco().subtract(request.saldoLibro()));
        conciliacion.setEstado("PENDIENTE");
        conciliacion.setObservaciones(request.observaciones());

        if (request.lineas() != null) {
            for (ConciliacionBancariaRequestDto.ConciliacionLineaRequestDto lineaReq : request.lineas()) {
                ErpConciliacionLineaJpa linea = new ErpConciliacionLineaJpa();
                linea.setFecha(lineaReq.fecha());
                linea.setReferencia(lineaReq.referencia());
                linea.setValorBanco(lineaReq.valorBanco());
                linea.setValorLibro(lineaReq.valorLibro());
                linea.setDiferencia(lineaReq.valorBanco().subtract(lineaReq.valorLibro()));
                linea.setEstado(lineaReq.estado());
                linea.setDescripcion(lineaReq.descripcion());
                if (lineaReq.movimientoTesoreriaId() != null) {
                    linea.setMovimientoTesoreriaId(lineaReq.movimientoTesoreriaId());
                }
                if (lineaReq.movimientoBancoId() != null) {
                    linea.setMovimientoBancoId(lineaReq.movimientoBancoId());
                }
                conciliacion.agregarLinea(linea);
            }
        }

        BigDecimal totalLibro = conciliacion.getLineas().stream()
                .map(ErpConciliacionLineaJpa::getValorLibro)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalBanco = conciliacion.getLineas().stream()
                .map(ErpConciliacionLineaJpa::getValorBanco)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        conciliacion.setSaldoLibro(totalLibro);
        conciliacion.setSaldoBanco(totalBanco);
        conciliacion.setDiferencia(totalBanco.subtract(totalLibro));

        conciliacion.setEstado(conciliacion.getLineas().size() == 0 ? "PENDIENTE" :
                conciliacion.getLineas().stream().allMatch(l -> "COINCIDE".equals(l.getEstado())) ? "CONCILIADA" : "CON_DIFERENCIAS");

        return toDtoConciliacion(conciliaciones.save(conciliacion));
    }

    @Transactional(readOnly = true)
    public List<ConciliacionBancariaDto> listarConciliaciones(Long empresaId) {
        return conciliaciones.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream()
                .map(this::toDtoConciliacion).toList();
    }

    @Transactional(readOnly = true)
    public ConciliacionBancariaDto obtenerConciliacion(Long empresaId, Long conciliacionId) {
        return conciliaciones.findByIdAndEmpresaId(conciliacionId, empresaId)
                .map(this::toDtoConciliacion)
                .orElseThrow(() -> new IllegalArgumentException("Conciliación no encontrada"));
    }

    // ===== MOVIMIENTOS RECURRENTES =====
    public MovimientoRecurrenteDto crearMovimientoRecurrente(Long empresaId, MovimientoRecurrenteRequestDto request) {
        ErpCuentaBancariaJpa cuenta = cuentaActiva(empresaId, request.cuentaBancariaId());

        ErpMovimientoRecurrenteJpa e = new ErpMovimientoRecurrenteJpa();
        e.setEmpresaId(empresaId);
        e.setCuentaBancariaId(request.cuentaBancariaId());
        e.setTipo(req(request.tipo(), "tipo"));
        e.setFechaProxima(request.fechaProxima());
        e.setFechaFin(request.fechaFin());
        e.setFrecuenciaDias(request.frecuenciaDias());
        e.setValor(monto(request.valor()));
        e.setTipoMovimiento(request.tipoMovimiento());
        e.setDescripcion(request.descripcion());
        e.setReferenciaTipo(request.referenciaTipo());
        e.setReferenciaId(request.referenciaId());
        e.setMaxEjecuciones(request.maxEjecuciones());
        e.setActivo(true);

        return toDtoMovimientoRecurrente(movimientosRecurrentes.save(e));
    }

    @Transactional(readOnly = true)
    public List<MovimientoRecurrenteDto> listarMovimientosRecurrentes(Long empresaId) {
        return movimientosRecurrentes.findByEmpresaIdAndActivo(empresaId, true).stream()
                .map(this::toDtoMovimientoRecurrente).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoRecurrenteDto> listarMovimientosRecurrentesPendientes(Long empresaId, LocalDate fechaHasta) {
        return movimientosRecurrentes.findByEmpresaIdAndActivoAndFechaProximaLessThanEqual(empresaId, true, fechaHasta).stream()
                .map(this::toDtoMovimientoRecurrente).toList();
    }

    @Transactional
    public void procesarMovimientosRecurrentes() {
        LocalDate hoy = LocalDate.now();
        List<ErpMovimientoRecurrenteJpa> pendientes = movimientosRecurrentes.findByFechaProximaLessThanEqual(hoy);
        for (ErpMovimientoRecurrenteJpa mov : pendientes) {
            if (!mov.getActivo()) continue;
            if (mov.getFechaFin() != null && mov.getFechaFin().isBefore(LocalDate.now())) {
                mov.setActivo(false);
                movimientosRecurrentes.save(mov);
                continue;
            }
            if (mov.getMaxEjecuciones() != null && mov.getVecesEjecutado() >= mov.getMaxEjecuciones()) {
                mov.setActivo(false);
                movimientosRecurrentes.save(mov);
                continue;
            }

            ErpCuentaBancariaJpa cuenta = cuentas.findByIdAndEmpresaId(mov.getCuentaBancariaId(), mov.getEmpresaId())
                    .orElseThrow(() -> new IllegalStateException("Cuenta bancaria no encontrada para movimiento recurrente " + mov.getId()));

            BigDecimal saldoAnterior = cuenta.getSaldo();
            if ("EGRESO".equalsIgnoreCase(mov.getTipo())) {
                if (cuenta.getSaldo().compareTo(mov.getValor()) < 0) {
                    continue;
                }
                cuenta.setSaldo(cuenta.getSaldo().subtract(mov.getValor()));
            } else {
                cuenta.setSaldo(cuenta.getSaldo().add(mov.getValor()));
            }
            cuentas.save(cuenta);

            guardarMovimiento(mov.getEmpresaId(), mov.getCuentaBancariaId(),
                    "EGRESO".equalsIgnoreCase(mov.getTipo()) ? TipoMovimientoTesoreria.EGRESO : TipoMovimientoTesoreria.INGRESO,
                    LocalDate.now(), mov.getValor(), cuenta.getSaldo().subtract(mov.getValor()), cuenta.getSaldo(),
                    mov.getReferenciaTipo(), mov.getReferenciaId(), mov.getDescripcion());

            mov.setUltimaEjecucion(LocalDate.now());
            mov.setVecesEjecutado(mov.getVecesEjecutado() + 1);
            mov.setFechaProxima(mov.getFechaProxima().plusDays(mov.getFrecuenciaDias()));
            if (mov.getFechaFin() != null && mov.getFechaProxima().isAfter(mov.getFechaFin())) {
                mov.setActivo(false);
            }
            if (mov.getMaxEjecuciones() != null && mov.getVecesEjecutado() >= mov.getMaxEjecuciones()) {
                mov.setActivo(false);
            }
            movimientosRecurrentes.save(mov);
        }
    }

    // ===== MAPPERS =====
    private ConciliacionBancariaDto toDtoConciliacion(ErpConciliacionBancariaJpa e) {
        List<ConciliacionBancariaDto.ConciliacionLineaDto> lineasDto = e.getLineas().stream()
                .map(l -> new ConciliacionBancariaDto.ConciliacionLineaDto(
                        l.getId(),
                        l.getFecha(),
                        l.getReferencia(),
                        l.getValorBanco(),
                        l.getValorLibro(),
                        l.getDiferencia(),
                        l.getEstado(),
                        l.getDescripcion(),
                        l.getCreatedAt()
                )).toList();
        return new ConciliacionBancariaDto(
                e.getId(), e.getEmpresaId(), e.getCuentaBancariaId(),
                e.getFecha(), e.getSaldoBanco(), e.getSaldoLibro(),
                e.getDiferencia(), e.getEstado(), e.getObservaciones(),
                lineasDto, e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private MovimientoRecurrenteDto toDtoMovimientoRecurrente(ErpMovimientoRecurrenteJpa e) {
        return new MovimientoRecurrenteDto(
                e.getId(), e.getEmpresaId(), e.getCuentaBancariaId(),
                e.getTipo(), e.getFechaProxima(), e.getFechaFin(),
                e.getFrecuenciaDias(), e.getValor(), e.getTipoMovimiento(),
                e.getDescripcion(), e.getReferenciaTipo(), e.getReferenciaId(),
                e.getActivo(), e.getUltimaEjecucion(), e.getVecesEjecutado(),
                e.getMaxEjecuciones(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private String req(String v, String campo) { if (v == null || v.isBlank()) throw new IllegalArgumentException("Campo requerido: " + campo); return v.trim(); }
    private BigDecimal monto(BigDecimal v) { if (v == null || v.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Valor debe ser mayor a cero"); return v; }
    private BigDecimal nvl(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    private String nvlStr(String v) { return v == null ? "" : v; }
    private CuentaBancariaDto toDto(ErpCuentaBancariaJpa e) { return new CuentaBancariaDto(e.getId(), e.getEmpresaId(), e.getBanco(), e.getNumeroCuenta(), e.getTipoCuenta(), e.getMoneda(), e.getSaldo(), e.isActiva(), e.getEstado(), e.getCreatedAt(), e.getUpdatedAt()); }
    private MovimientoTesoreriaDto toDto(ErpMovimientoTesoreriaJpa e) { return new MovimientoTesoreriaDto(e.getId(), e.getEmpresaId(), e.getCuentaBancariaId(), e.getTipo(), e.getFecha(), e.getValor(), e.getSaldoAnterior(), e.getSaldoNuevo(), e.getReferenciaTipo(), e.getReferenciaId(), e.getEstado(), e.getDescripcion(), e.getCreatedAt()); }
    private PagoProveedorDto toDto(ErpPagoProveedorJpa e) { return new PagoProveedorDto(e.getId(), e.getEmpresaId(), e.getCompraId(), e.getCuentaBancariaId(), e.getProveedorId(), e.getProveedorNombre(), e.getFecha(), e.getValor(), e.getMedioPago(), e.getReferencia(), e.getEstado(), e.getObservaciones(), e.getCreatedAt()); }
    private CobroClienteDto toDto(ErpCobroClienteJpa e) { return new CobroClienteDto(e.getId(), e.getEmpresaId(), e.getPedidoId(), e.getCuentaBancariaId(), e.getClienteId(), e.getClienteNombre(), e.getFecha(), e.getValor(), e.getMedioPago(), e.getReferencia(), e.getEstado(), e.getObservaciones(), e.getCreatedAt()); }
}