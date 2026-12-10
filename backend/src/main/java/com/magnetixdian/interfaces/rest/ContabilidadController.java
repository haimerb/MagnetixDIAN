package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.ServicioAsientos;
import com.magnetixdian.application.ServicioAsientosPendientes;
import com.magnetixdian.application.ServicioCentrosCosto;
import com.magnetixdian.application.ServicioConciliacion;
import com.magnetixdian.application.ServicioContabilizacion;
import com.magnetixdian.application.ServicioExportacionReportes;
import com.magnetixdian.application.ServicioPeriodos;
import com.magnetixdian.application.ServicioPlanCuentas;
import com.magnetixdian.application.ServicioReportesContables;
import com.magnetixdian.application.ServicioTerceros;
import com.magnetixdian.infrastructure.persistence.ConciliacionTesoreriaJpa;
import com.magnetixdian.interfaces.dto.AsientoContableDto;
import com.magnetixdian.interfaces.dto.AsientoPendienteDto;
import com.magnetixdian.interfaces.dto.BalanceComprobacionDto;
import com.magnetixdian.interfaces.dto.CentroCostoDto;
import com.magnetixdian.interfaces.dto.CuentaContableDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroDto;
import com.magnetixdian.interfaces.dto.FlujoEfectivoDto;
import com.magnetixdian.interfaces.dto.MovimientoContableDto;
import com.magnetixdian.interfaces.dto.PaginaDto;
import com.magnetixdian.interfaces.dto.PeriodoContableDto;
import com.magnetixdian.interfaces.dto.RegimenContableDto;
import com.magnetixdian.interfaces.dto.ResultadoConciliacionDto;
import com.magnetixdian.interfaces.dto.GuardarConciliacionTesoreriaRequest;
import com.magnetixdian.interfaces.dto.ResultadoConciliacionTesoreriaDto;
import com.magnetixdian.interfaces.dto.ResumenContableDto;
import com.magnetixdian.interfaces.dto.SolicitudAsientoDto;
import com.magnetixdian.interfaces.dto.SolicitudCentroCostoDto;
import com.magnetixdian.interfaces.dto.SolicitudConciliacionTesoreriaDto;
import com.magnetixdian.interfaces.dto.SolicitudCuentaContableDto;
import com.magnetixdian.interfaces.dto.SolicitudEstadoAsientoDto;
import com.magnetixdian.interfaces.dto.SolicitudPeriodoDto;
import com.magnetixdian.interfaces.dto.SolicitudTerceroDto;
import com.magnetixdian.interfaces.dto.TerceroContableDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroNiifDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroComparativoDto;
import com.magnetixdian.interfaces.dto.EstadoResultadosNiifDto;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/empresas/{empresaId}/contabilidad")
public class ContabilidadController {

    private final ServicioContabilizacion servicioContabilizacion;
    private final ServicioConciliacion servicioConciliacion;
    private final ServicioAsientos servicioAsientos;
    private final ServicioReportesContables servicioReportes;
    private final ServicioExportacionReportes servicioExportacionReportes;
    private final AutorizacionEmpresa autorizacion;
    private ServicioPlanCuentas servicioPlanCuentas;
    private ServicioPeriodos servicioPeriodos;
    private ServicioCentrosCosto servicioCentrosCosto;
    private ServicioTerceros servicioTerceros;
    private ServicioAsientosPendientes servicioAsientosPendientes;

    public ContabilidadController(ServicioContabilizacion servicioContabilizacion,
                                  ServicioConciliacion servicioConciliacion,
                                  ServicioAsientos servicioAsientos,
                                  ServicioReportesContables servicioReportes,
                                  ServicioExportacionReportes servicioExportacionReportes,
                                  AutorizacionEmpresa autorizacion) {
        this.servicioContabilizacion = servicioContabilizacion;
        this.servicioConciliacion = servicioConciliacion;
        this.servicioAsientos = servicioAsientos;
        this.servicioReportes = servicioReportes;
        this.servicioExportacionReportes = servicioExportacionReportes;
        this.autorizacion = autorizacion;
    }

    @Autowired(required = false)
    public void setServicioPlanCuentas(ServicioPlanCuentas servicioPlanCuentas) {
        this.servicioPlanCuentas = servicioPlanCuentas;
    }

    @Autowired(required = false)
    public void setServicioPeriodos(ServicioPeriodos servicioPeriodos) {
        this.servicioPeriodos = servicioPeriodos;
    }

    @Autowired(required = false)
    public void setServicioCentrosCosto(ServicioCentrosCosto servicioCentrosCosto) {
        this.servicioCentrosCosto = servicioCentrosCosto;
    }

    @Autowired(required = false)
    public void setServicioTerceros(ServicioTerceros servicioTerceros) {
        this.servicioTerceros = servicioTerceros;
    }

    @Autowired(required = false)
    public void setServicioAsientosPendientes(ServicioAsientosPendientes servicioAsientosPendientes) {
        this.servicioAsientosPendientes = servicioAsientosPendientes;
    }

    @GetMapping("/puc")
    public ResponseEntity<List<CuentaContableDto>> puc(@PathVariable Long empresaId,
                                                       Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioPlanCuentas.listarDto(empresaId));
    }

    @PostMapping("/puc")
    public ResponseEntity<CuentaContableDto> crearCuenta(@PathVariable Long empresaId,
                                                        @RequestBody SolicitudCuentaContableDto solicitud,
                                                        Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioPlanCuentas.crear(empresaId, solicitud));
    }

    @GetMapping("/regimen")
    public ResponseEntity<RegimenContableDto> regimen(@PathVariable Long empresaId,
                                                      Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioPlanCuentas.regimen(empresaId));
    }

    @PutMapping("/regimen")
    public ResponseEntity<RegimenContableDto> cambiarRegimen(@PathVariable Long empresaId,
                                                             @RequestParam("regimenNiif") String regimenNiif,
                                                             Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioPlanCuentas.cambiarRegimen(empresaId, regimenNiif));
    }

    @GetMapping("/periodos")
    public ResponseEntity<List<PeriodoContableDto>> periodos(@PathVariable Long empresaId,
                                                             Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioPeriodos.listar(empresaId));
    }

    @PostMapping("/periodos")
    public ResponseEntity<PeriodoContableDto> crearPeriodo(@PathVariable Long empresaId,
                                                           @RequestBody SolicitudPeriodoDto solicitud,
                                                           Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioPeriodos.crear(empresaId, solicitud));
    }

    @PostMapping("/periodos/cerrar-anio-mes")
    public ResponseEntity<String> cerrarPeriodoAnioMes(
            @PathVariable Long empresaId,
            @RequestParam Integer anio,
            @RequestParam Integer mes,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        servicioPeriodos.cerrarPeriodo(empresaId, anio, mes);
        return ResponseEntity.ok("Periodo cerrado exitosamente");
    }







    @PostMapping("/periodos/{periodoId}/reapertura")
    public ResponseEntity<MovimientoContableDto> reabrirPeriodo(
            @PathVariable Long periodoId,
            @RequestParam Long empresaId,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        MovimientoContableDto asiento = servicioPeriodos.generarAsientoReapertura(empresaId, periodoId, periodoId);
        return ResponseEntity.ok(asiento);
    }


        @GetMapping("/centros-costo")
    public ResponseEntity<List<CentroCostoDto>> centrosCosto(@PathVariable Long empresaId,
                                                             Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioCentrosCosto.listar(empresaId));
    }

    @PostMapping("/centros-costo")
    public ResponseEntity<CentroCostoDto> crearCentroCosto(@PathVariable Long empresaId,
                                                           @RequestBody SolicitudCentroCostoDto solicitud,
                                                           Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioCentrosCosto.crear(empresaId, solicitud));
    }

    @GetMapping("/terceros")
    public ResponseEntity<List<TerceroContableDto>> terceros(@PathVariable Long empresaId,
                                                             Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioTerceros.listar(empresaId));
    }

    @PostMapping("/terceros")
    public ResponseEntity<TerceroContableDto> crearTercero(@PathVariable Long empresaId,
                                                           @RequestBody SolicitudTerceroDto solicitud,
                                                           Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioTerceros.crear(empresaId, solicitud));
    }

    @GetMapping("/asientos")
    public ResponseEntity<List<AsientoContableDto>> asientos(@PathVariable Long empresaId,
                                                             Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioContabilizacion.listar(empresaId));
    }

    @GetMapping("/asientos/origen")
    public ResponseEntity<AsientoContableDto> asientoPorOrigen(@PathVariable Long empresaId,
                                                               @RequestParam String origen,
                                                               @RequestParam Long origenId,
                                                               @RequestParam String tipoEvento,
                                                               Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.of(servicioContabilizacion.buscarPorOrigen(
                empresaId, origen, origenId, tipoEvento));
    }

    @PostMapping("/asientos")
    public ResponseEntity<AsientoContableDto> crearAsiento(@PathVariable Long empresaId,
                                                           @RequestBody SolicitudAsientoDto solicitud,
                                                           Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioAsientos.crear(empresaId, solicitud));
    }

    @PatchMapping("/asientos/{asientoId}/estado")
    public ResponseEntity<AsientoContableDto> cambiarEstadoAsiento(
            @PathVariable Long empresaId,
            @PathVariable Long asientoId,
            @RequestBody SolicitudEstadoAsientoDto solicitud,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioAsientos.cambiarEstado(empresaId, asientoId, solicitud.estado()));
    }

    @GetMapping("/asientos-pendientes")
    public ResponseEntity<List<AsientoPendienteDto>> asientosPendientes(
            @PathVariable Long empresaId,
            @RequestParam(value = "estado", required = false) String estado,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioAsientosPendientes.listar(empresaId, estado));
    }

    @PostMapping("/asientos-pendientes/{pendienteId}/reintentar")
    public ResponseEntity<AsientoPendienteDto> reintentarAsientoPendiente(
            @PathVariable Long empresaId,
            @PathVariable Long pendienteId,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioAsientosPendientes.reintentar(empresaId, pendienteId));
    }

    @PostMapping("/asientos/{asientoId}/reversar")
    public ResponseEntity<AsientoContableDto> reversarAsiento(@PathVariable Long empresaId,
                                                              @PathVariable Long asientoId,
                                                              Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioAsientos.reversar(empresaId, asientoId));
    }

    @PostMapping("/periodos/{periodoId}/cerrar")
    public ResponseEntity<AsientoContableDto> cerrarPeriodo(@PathVariable Long empresaId,
                                                            @PathVariable Long periodoId,
                                                            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioAsientos.cerrarPeriodo(empresaId, periodoId));
    }

    @GetMapping("/reportes/libro-diario")
    public ResponseEntity<PaginaDto<AsientoContableDto>> libroDiario(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(value = "centroCostoId", required = false) Long centroCostoId,
            @RequestParam(value = "terceroId", required = false) Long terceroId,
            @RequestParam(value = "pagina", defaultValue = "0") int pagina,
            @RequestParam(value = "tamano", defaultValue = "20") int tamano,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.libroDiario(empresaId, fechaDesde, fechaHasta,
                centroCostoId, terceroId, pagina, tamano));
    }

    @GetMapping("/reportes/libro-mayor")
    public ResponseEntity<PaginaDto<MovimientoContableDto>> libroMayor(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(value = "codigoCuenta", required = false) String codigoCuenta,
            @RequestParam(value = "centroCostoId", required = false) Long centroCostoId,
            @RequestParam(value = "terceroId", required = false) Long terceroId,
            @RequestParam(value = "pagina", defaultValue = "0") int pagina,
            @RequestParam(value = "tamano", defaultValue = "20") int tamano,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.libroMayor(empresaId, fechaDesde, fechaHasta,
                codigoCuenta, centroCostoId, terceroId, pagina, tamano));
    }

    @GetMapping("/reportes/auxiliares")
    public ResponseEntity<PaginaDto<MovimientoContableDto>> auxiliares(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(value = "codigoCuenta", required = false) String codigoCuenta,
            @RequestParam(value = "centroCostoId", required = false) Long centroCostoId,
            @RequestParam(value = "terceroId", required = false) Long terceroId,
            @RequestParam(value = "pagina", defaultValue = "0") int pagina,
            @RequestParam(value = "tamano", defaultValue = "20") int tamano,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.auxiliar(empresaId, fechaDesde, fechaHasta,
                codigoCuenta, centroCostoId, terceroId, pagina, tamano));
    }

    @GetMapping("/reportes/reporte-tercero-con-asiento")
    public ResponseEntity<PaginaDto<MovimientoContableDto>> reporteTerceroConAsiento(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(value = "pagina", defaultValue = "0") int pagina,
            @RequestParam(value = "tamano", defaultValue = "20") int tamano,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.reportePorTerceroConAsiento(empresaId, fechaDesde, fechaHasta, pagina, tamano));
    }

    @GetMapping("/reportes/balance-comprobacion")
    public ResponseEntity<BalanceComprobacionDto> balanceComprobacion(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.balanceComprobacion(empresaId, fechaDesde, fechaHasta));
    }

    @GetMapping("/reportes/balance-general")
    public ResponseEntity<EstadoFinancieroDto> balanceGeneral(
            @PathVariable Long empresaId,
            @RequestParam("fechaCorte") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.balanceGeneral(empresaId, fechaCorte));
    }

    @GetMapping("/reportes/estado-resultados")
    public ResponseEntity<EstadoFinancieroDto> estadoResultados(
            @PathVariable Long empresaId,
            @RequestParam("fechaDesde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam("fechaHasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.estadoResultados(empresaId, fechaDesde, fechaHasta));
    }

    @GetMapping("/reportes/estado-resultados-niif")
    public ResponseEntity<EstadoResultadosNiifDto> estadoResultadosNiif(
            @PathVariable Long empresaId,
            @RequestParam("fechaDesde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam("fechaHasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.estadoResultadosNiif(empresaId, fechaDesde, fechaHasta));
    }

    @GetMapping("/reportes/flujo-efectivo")
    public ResponseEntity<FlujoEfectivoDto> flujoEfectivo(
            @PathVariable Long empresaId,
            @RequestParam("fechaDesde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam("fechaHasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.flujoEfectivo(empresaId, fechaDesde, fechaHasta));
    }

    @GetMapping("/reportes/balance-general-niif")
    public ResponseEntity<EstadoFinancieroNiifDto> balanceGeneralNiif(
            @PathVariable Long empresaId,
            @RequestParam("fechaCorte") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.balanceGeneralNiif(empresaId, fechaCorte));
    }

    @GetMapping("/reportes/balance-general-comparativo")
    public ResponseEntity<EstadoFinancieroComparativoDto> balanceGeneralComparativo(
            @PathVariable Long empresaId,
            @RequestParam("fechaCorte") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte,
            @RequestParam(value = "fechaComparativa", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaComparativa,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        LocalDate corteComparativo = fechaComparativa != null ? fechaComparativa : fechaCorte.minusYears(1);
        return ResponseEntity.ok(servicioReportes.balanceGeneralComparativo(
                empresaId, null, fechaCorte, null, corteComparativo));
    }

    @GetMapping("/reportes/estado-resultados-comparativo")
    public ResponseEntity<EstadoFinancieroComparativoDto> estadoResultadosComparativo(
            @PathVariable Long empresaId,
            @RequestParam("fechaDesde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam("fechaHasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(value = "fechaDesdeComparativa", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesdeComparativa,
            @RequestParam(value = "fechaHastaComparativa", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHastaComparativa,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        LocalDate desdeComparativo = fechaDesdeComparativa != null
                ? fechaDesdeComparativa : fechaDesde.minusYears(1);
        LocalDate hastaComparativo = fechaHastaComparativa != null
                ? fechaHastaComparativa : fechaHasta.minusYears(1);
        return ResponseEntity.ok(servicioReportes.estadoResultadosComparativo(
                empresaId, fechaDesde, fechaHasta, desdeComparativo, hastaComparativo));
    }

    @GetMapping("/reportes/{reporte}/export")
    public ResponseEntity<byte[]> exportarReporte(
            @PathVariable Long empresaId,
            @PathVariable String reporte,
            @RequestParam(defaultValue = "xlsx") String formato,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(value = "fechaCorte", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte,
            @RequestParam(value = "codigoCuenta", required = false) String codigoCuenta,
            @RequestParam(value = "centroCostoId", required = false) Long centroCostoId,
            @RequestParam(value = "terceroId", required = false) Long terceroId,
            @RequestParam(value = "fechaComparativa", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaComparativa,
            @RequestParam(value = "fechaDesdeComparativa", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesdeComparativa,
            @RequestParam(value = "fechaHastaComparativa", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHastaComparativa,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        byte[] archivo = servicioExportacionReportes.exportar(empresaId, reporte, formato, fechaDesde,
                fechaHasta, fechaCorte, codigoCuenta, centroCostoId, terceroId, fechaComparativa,
                fechaDesdeComparativa, fechaHastaComparativa);
        String formatoNormalizado = formato == null ? "xlsx" : formato.trim().toLowerCase();
        String ext = "pdf".equals(formatoNormalizado) ? "pdf" : "xlsx";
        String mediaType = "pdf".equals(ext)
                ? MediaType.APPLICATION_PDF_VALUE
                : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        LocalDate fechaNombre = fechaHasta != null ? fechaHasta : (fechaCorte != null ? fechaCorte : LocalDate.now());
        String nombre = reporte + "-" + empresaId + "-" + fechaNombre + "." + ext;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .header(HttpHeaders.CONTENT_TYPE, mediaType)
                .body(archivo);
    }

    @PostMapping("/conciliacion")
    public ResponseEntity<ResultadoConciliacionDto> conciliar(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(value = "direccion", required = false) String direccion,
            @RequestParam(value = "tipoDocumento", required = false) String tipoDocumento,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioConciliacion.conciliar(
                empresaId, fechaDesde, fechaHasta, direccion, tipoDocumento));
    }

    @PostMapping("/conciliacion/tesoreria")
    public ResponseEntity<ResultadoConciliacionTesoreriaDto> conciliarTesoreria(
            @PathVariable Long empresaId,
            @RequestBody SolicitudConciliacionTesoreriaDto solicitud,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioConciliacion.conciliarTesoreria(
                empresaId, solicitud.movimientosBanco()));
    }

    @PostMapping("/conciliacion/tesoreria/guardar")
    public ResponseEntity<ConciliacionTesoreriaJpa> guardarConciliacionTesoreria(
            @PathVariable Long empresaId,
            @RequestBody GuardarConciliacionTesoreriaRequest solicitud,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        ConciliacionTesoreriaJpa guardada = servicioConciliacion.guardarConciliacionTesoreria(
                empresaId, solicitud.resultado(), solicitud.movimientosBanco());
        return ResponseEntity.ok(guardada);
    }

    @GetMapping("/reportes/resumen-cuentas")
    public ResponseEntity<List<ResumenContableDto>> resumenPorCuenta(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.resumenPorCuenta(empresaId, fechaDesde, fechaHasta));
    }

    @GetMapping("/reportes/resumen-terceros")
    public ResponseEntity<List<ResumenContableDto>> resumenPorTercero(
            @PathVariable Long empresaId,
            @RequestParam(value = "fechaDesde", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(value = "fechaHasta", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(servicioReportes.resumenPorTercero(empresaId, fechaDesde, fechaHasta));
    }
}
