package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.erp.*;
import com.magnetixdian.interfaces.dto.erp.*;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/empresas/{empresaId}/erp")
public class ErpController {

    private final ServicioVentas ventas;
    private final ServicioCompras compras;
    private final ServicioInventario inventario;
    private final ServicioTesoreria tesoreria;
    private final ServicioActivos activos;
    private final ServicioIntegracionesErp integraciones;
    private final AutorizacionEmpresa autorizacion;

    public ErpController(ServicioVentas ventas, ServicioCompras compras, ServicioInventario inventario,
                         ServicioTesoreria tesoreria, ServicioActivos activos, ServicioIntegracionesErp integraciones,
                         AutorizacionEmpresa autorizacion) {
        this.ventas = ventas;
        this.compras = compras;
        this.inventario = inventario;
        this.tesoreria = tesoreria;
        this.activos = activos;
        this.integraciones = integraciones;
        this.autorizacion = autorizacion;
    }

    @PostMapping("/ventas/ordenes")
    public ResponseEntity<OrdenVentaDto> crearOrden(@PathVariable Long empresaId, @RequestBody OrdenVentaRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.crearOrden(empresaId, request));
    }

    @GetMapping("/ventas/ordenes")
    public ResponseEntity<List<OrdenVentaDto>> listarOrdenes(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.listarOrdenes(empresaId));
    }

    @PostMapping("/ventas/pedidos")
    public ResponseEntity<PedidoDto> crearPedido(@PathVariable Long empresaId, @RequestBody PedidoRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.crearPedido(empresaId, request));
    }

    @GetMapping("/ventas/pedidos")
    public ResponseEntity<List<PedidoDto>> listarPedidos(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.listarPedidos(empresaId));
    }

    @PostMapping("/ventas/pedidos/{pedidoId}/aprobar")
    public ResponseEntity<PedidoDto> aprobarPedido(@PathVariable Long empresaId, @PathVariable Long pedidoId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.aprobarPedido(empresaId, pedidoId));
    }

    @PostMapping("/compras/ordenes")
    public ResponseEntity<CompraDto> crearCompra(@PathVariable Long empresaId, @RequestBody CompraRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.crearOrdenCompra(empresaId, request));
    }

    @GetMapping("/compras/ordenes")
    public ResponseEntity<List<CompraDto>> listarCompras(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.listarCompras(empresaId));
    }

    @PostMapping("/compras/ordenes/{compraId}/recepciones")
    public ResponseEntity<RecepcionDto> recibirCompra(@PathVariable Long empresaId, @PathVariable Long compraId, @RequestBody RecepcionRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.recibirCompra(empresaId, compraId, request));
    }

    @GetMapping("/compras/recepciones")
    public ResponseEntity<List<RecepcionDto>> listarRecepciones(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.listarRecepciones(empresaId));
    }

    // ===== 3-WAY MATCH =====
    @PostMapping("/compras/match-tres-vias")
    public ResponseEntity<MatchTresViasDto> matchTresVias(@PathVariable Long empresaId, @RequestBody MatchTresViasRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.matchTresVias(empresaId, request));
    }

    @PostMapping("/compras/{compraId}/vincular-factura")
    public ResponseEntity<MatchTresViasDto> vincularFactura(@PathVariable Long empresaId, @PathVariable Long compraId, @RequestParam Long facturaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.vincularFacturaYMatch(empresaId, compraId, facturaId));
    }

    // ===== REQUISICIONES =====
    @PostMapping("/compras/requisiciones")
    public ResponseEntity<RequisicionDto> crearRequisicion(@PathVariable Long empresaId, @RequestBody RequisicionRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.crearRequisicion(empresaId, request));
    }

    @GetMapping("/compras/requisiciones")
    public ResponseEntity<List<RequisicionDto>> listarRequisiciones(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.listarRequisiciones(empresaId));
    }

    @PutMapping("/compras/requisiciones/{requisicionId}")
    public ResponseEntity<RequisicionDto> actualizarRequisicion(@PathVariable Long empresaId, @PathVariable Long requisicionId, @RequestBody RequisicionRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.actualizarRequisicion(empresaId, requisicionId, request));
    }

    @PutMapping("/compras/requisiciones/{requisicionId}/estado")
    public ResponseEntity<RequisicionDto> cambiarEstadoRequisicion(@PathVariable Long empresaId, @PathVariable Long requisicionId, @RequestParam String estado, @RequestParam(required = false) String aprobadoPor, @RequestParam(required = false) String motivoRechazo, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(compras.cambiarEstadoRequisicion(empresaId, requisicionId, estado, aprobadoPor, motivoRechazo));
    }

    @PostMapping("/inventario/movimientos")
    public ResponseEntity<MovimientoInventarioDto> registrarMovimiento(@PathVariable Long empresaId, @RequestBody MovimientoInventarioRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.registrarMovimiento(empresaId, request));
    }

    @PostMapping("/inventario/traslados")
    public ResponseEntity<TrasladoInventarioDto> trasladarInventario(@PathVariable Long empresaId, @RequestBody TrasladoInventarioRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.trasladar(empresaId, request));
    }

    @GetMapping("/inventario/movimientos")
    public ResponseEntity<List<MovimientoInventarioDto>> listarMovimientos(@PathVariable Long empresaId, @RequestParam(required = false) String bodega, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.listarMovimientos(empresaId, bodega));
    }

    @GetMapping("/inventario/existencias")
    public ResponseEntity<List<ExistenciaInventarioDto>> listarExistencias(@PathVariable Long empresaId, @RequestParam(required = false) String bodega, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.listarExistencias(empresaId, bodega));
    }

    @PostMapping("/tesoreria/cuentas-bancarias")
    public ResponseEntity<CuentaBancariaDto> crearCuenta(@PathVariable Long empresaId, @RequestBody CuentaBancariaRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.crearCuenta(empresaId, request));
    }

    @GetMapping("/tesoreria/cuentas-bancarias")
    public ResponseEntity<List<CuentaBancariaDto>> listarCuentas(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.listarCuentas(empresaId));
    }

    @GetMapping("/tesoreria/movimientos")
    public ResponseEntity<List<MovimientoTesoreriaDto>> listarMovimientosTesoreria(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.listarMovimientos(empresaId));
    }

    @PostMapping("/tesoreria/pagos-proveedor")
    public ResponseEntity<PagoProveedorDto> registrarPagoProveedor(@PathVariable Long empresaId, @RequestBody PagoProveedorRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.registrarPagoProveedor(empresaId, request));
    }

    @GetMapping("/tesoreria/pagos-proveedor")
    public ResponseEntity<List<PagoProveedorDto>> listarPagosProveedor(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.listarPagosProveedor(empresaId));
    }

    @PostMapping("/tesoreria/cobros-cliente")
    public ResponseEntity<CobroClienteDto> registrarCobroCliente(@PathVariable Long empresaId, @RequestBody CobroClienteRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.registrarCobroCliente(empresaId, request));
    }

    @GetMapping("/tesoreria/cobros-cliente")
    public ResponseEntity<List<CobroClienteDto>> listarCobrosCliente(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.listarCobrosCliente(empresaId));
    }

    @GetMapping("/tesoreria/proyeccion-caja")
    public ResponseEntity<ProyeccionCajaDto> proyeccionCaja(@PathVariable Long empresaId,
                                                            @RequestParam(defaultValue = "90") int diasHorizonte,
                                                            Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.proyeccionCaja(empresaId, diasHorizonte));
    }

    @PostMapping("/activos")
    public ResponseEntity<ActivoDto> darAltaActivo(@PathVariable Long empresaId, @RequestBody ActivoRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(activos.darAlta(empresaId, request));
    }

    @GetMapping("/activos")
    public ResponseEntity<List<ActivoDto>> listarActivos(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(activos.listar(empresaId));
    }

    @PostMapping("/activos/{activoId}/depreciaciones")
    public ResponseEntity<DepreciacionDto> depreciarActivo(@PathVariable Long empresaId, @PathVariable Long activoId, @RequestBody(required = false) DepreciacionRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(activos.calcularDepreciacion(empresaId, activoId, request == null ? new DepreciacionRequestDto(null, null) : request));
    }

    @GetMapping("/activos/depreciaciones")
    public ResponseEntity<List<DepreciacionDto>> listarDepreciaciones(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(activos.listarDepreciaciones(empresaId));
    }

    @PostMapping("/activos/{activoId}/baja")
    public ResponseEntity<ActivoDto> darBajaActivo(@PathVariable Long empresaId, @PathVariable Long activoId, @RequestBody(required = false) BajaActivoRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(activos.darBaja(empresaId, activoId, request));
    }

    @GetMapping("/integraciones")
    public ResponseEntity<List<IntegracionErpConfigDto>> listarIntegraciones(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(integraciones.listar(empresaId));
    }

    @PutMapping("/integraciones/{proveedor}")
    public ResponseEntity<IntegracionErpConfigDto> guardarIntegracion(@PathVariable Long empresaId, @PathVariable String proveedor, @RequestBody IntegracionErpConfigRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(integraciones.guardar(empresaId, proveedor, request));
    }

    @PostMapping("/integraciones/{proveedor}/sincronizar")
    public ResponseEntity<SincronizacionErpDto> sincronizar(@PathVariable Long empresaId, @PathVariable String proveedor, @RequestParam(defaultValue = "GENERAL") String tipo, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(integraciones.sincronizar(empresaId, proveedor, tipo));
    }

    // ===== LEADS =====
    @PostMapping("/crm/leads")
    public ResponseEntity<LeadDto> crearLead(@PathVariable Long empresaId, @RequestBody LeadRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.crearLead(empresaId, request));
    }

    @GetMapping("/crm/leads")
    public ResponseEntity<List<LeadDto>> listarLeads(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.listarLeads(empresaId));
    }

    @PutMapping("/crm/leads/{leadId}")
    public ResponseEntity<LeadDto> actualizarLead(@PathVariable Long empresaId, @PathVariable Long leadId, @RequestBody LeadRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.actualizarLead(empresaId, leadId, request));
    }

    @PutMapping("/crm/leads/{leadId}/estado")
    public ResponseEntity<LeadDto> cambiarEstadoLead(@PathVariable Long empresaId, @PathVariable Long leadId, @RequestParam String estado, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.cambiarEstadoLead(empresaId, leadId, estado));
    }

    // ===== OPORTUNIDADES =====
    @PostMapping("/crm/oportunidades")
    public ResponseEntity<OportunidadDto> crearOportunidad(@PathVariable Long empresaId, @RequestBody OportunidadRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.crearOportunidad(empresaId, request));
    }

    @GetMapping("/crm/oportunidades")
    public ResponseEntity<List<OportunidadDto>> listarOportunidades(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.listarOportunidades(empresaId));
    }

    @PutMapping("/crm/oportunidades/{oportunidadId}")
    public ResponseEntity<OportunidadDto> actualizarOportunidad(@PathVariable Long empresaId, @PathVariable Long oportunidadId, @RequestBody OportunidadRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.actualizarOportunidad(empresaId, oportunidadId, request));
    }

    @PutMapping("/crm/oportunidades/{oportunidadId}/estado")
    public ResponseEntity<OportunidadDto> cambiarEstadoOportunidad(@PathVariable Long empresaId, @PathVariable Long oportunidadId, @RequestParam String estado, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.cambiarEstadoOportunidad(empresaId, oportunidadId, estado));
    }

    // ===== COTIZACIONES =====
    @PostMapping("/crm/cotizaciones")
    public ResponseEntity<CotizacionDto> crearCotizacion(@PathVariable Long empresaId, @RequestBody CotizacionRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.crearCotizacion(empresaId, request));
    }

    @GetMapping("/crm/cotizaciones")
    public ResponseEntity<List<CotizacionDto>> listarCotizaciones(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.listarCotizaciones(empresaId));
    }

    @PutMapping("/crm/cotizaciones/{cotizacionId}")
    public ResponseEntity<CotizacionDto> actualizarCotizacion(@PathVariable Long empresaId, @PathVariable Long cotizacionId, @RequestBody CotizacionRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.actualizarCotizacion(empresaId, cotizacionId, request));
    }

    @PutMapping("/crm/cotizaciones/{cotizacionId}/estado")
    public ResponseEntity<CotizacionDto> cambiarEstadoCotizacion(@PathVariable Long empresaId, @PathVariable Long cotizacionId, @RequestParam String estado, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(ventas.cambiarEstadoCotizacion(empresaId, cotizacionId, estado));
    }
    // ===== BODEGAS =====
    @PostMapping("/inventario/bodegas")
    public ResponseEntity<BodegaDto> crearBodega(@PathVariable Long empresaId, @RequestBody BodegaRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.crearBodega(empresaId, request));
    }

    @GetMapping("/inventario/bodegas")
    public ResponseEntity<List<BodegaDto>> listarBodegas(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.listarBodegas(empresaId));
    }

    @GetMapping("/inventario/bodegas/activas")
    public ResponseEntity<List<BodegaDto>> listarBodegasActivas(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.listarBodegasActivas(empresaId));
    }

    @PutMapping("/inventario/bodegas/{bodegaId}")
    public ResponseEntity<BodegaDto> actualizarBodega(@PathVariable Long empresaId, @PathVariable Long bodegaId, @RequestBody BodegaRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.actualizarBodega(empresaId, bodegaId, request));
    }

    @PutMapping("/inventario/bodegas/{bodegaId}/estado")
    public ResponseEntity<BodegaDto> cambiarEstadoBodega(@PathVariable Long empresaId, @PathVariable Long bodegaId, @RequestParam Boolean activa, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(inventario.cambiarEstadoBodega(empresaId, bodegaId, activa));
    }

    // ===== CONCILIACIÓN BANCARIA =====
    @PostMapping("/tesoreria/conciliacion")
    public ResponseEntity<ConciliacionBancariaDto> conciliarBancaria(@PathVariable Long empresaId, @RequestBody ConciliacionBancariaRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.conciliarBancaria(empresaId, request));
    }

    @GetMapping("/tesoreria/conciliacion")
    public ResponseEntity<List<ConciliacionBancariaDto>> listarConciliaciones(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.listarConciliaciones(empresaId));
    }

    @GetMapping("/tesoreria/conciliacion/{conciliacionId}")
    public ResponseEntity<ConciliacionBancariaDto> obtenerConciliacion(@PathVariable Long empresaId, @PathVariable Long conciliacionId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.obtenerConciliacion(empresaId, conciliacionId));
    }

    // ===== MOVIMIENTOS RECURRENTES =====
    @PostMapping("/tesoreria/movimientos-recurrentes")
    public ResponseEntity<MovimientoRecurrenteDto> crearMovimientoRecurrente(@PathVariable Long empresaId, @RequestBody MovimientoRecurrenteRequestDto request, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.crearMovimientoRecurrente(empresaId, request));
    }

    @GetMapping("/tesoreria/movimientos-recurrentes")
    public ResponseEntity<List<MovimientoRecurrenteDto>> listarMovimientosRecurrentes(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.listarMovimientosRecurrentes(empresaId));
    }

    @GetMapping("/tesoreria/movimientos-recurrentes/pendientes")
    public ResponseEntity<List<MovimientoRecurrenteDto>> listarMovimientosRecurrentesPendientes(@PathVariable Long empresaId, @RequestParam LocalDate fechaHasta, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        return ResponseEntity.ok(tesoreria.listarMovimientosRecurrentesPendientes(empresaId, fechaHasta));
    }

    @PostMapping("/tesoreria/procesar-recurrentes")
    public ResponseEntity<Void> procesarMovimientosRecurrentes(@PathVariable Long empresaId, Authentication auth) {
        autorizacion.verificar(empresaId, auth);
        tesoreria.procesarMovimientosRecurrentes();
        return ResponseEntity.ok().build();
    }
}
