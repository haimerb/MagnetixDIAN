package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.ServicioAnalytics;
import com.magnetixdian.application.ServicioExportacionReportes;
import com.magnetixdian.interfaces.dto.AnalyticsKpiDto;
import com.magnetixdian.interfaces.dto.AnalyticsWidgetDto;
import com.magnetixdian.interfaces.dto.DashboardConfigDto;
import com.magnetixdian.interfaces.dto.ReporteProgramadoDto;
import com.magnetixdian.interfaces.dto.ReporteProgramadoRequestDto;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/empresas/{empresaId}/analytics")
public class AnalyticsController {

    private final ServicioAnalytics analytics;
    private final ServicioExportacionReportes exportacion;
    private final AutorizacionEmpresa autorizacion;

    public AnalyticsController(ServicioAnalytics analytics,
                               ServicioExportacionReportes exportacion,
                               AutorizacionEmpresa autorizacion) {
        this.analytics = analytics;
        this.exportacion = exportacion;
        this.autorizacion = autorizacion;
    }

    @GetMapping("/kpis")
    public ResponseEntity<List<AnalyticsKpiDto>> obtenerKpis(@PathVariable Long empresaId, Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(analytics.obtenerKpisDashboard(empresaId));
    }

    @GetMapping("/widgets")
    public ResponseEntity<List<AnalyticsWidgetDto>> obtenerWidgets(@PathVariable Long empresaId, Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(analytics.obtenerWidgetsDisponibles());
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardConfigDto> obtenerDashboard(@PathVariable Long empresaId, Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(analytics.obtenerConfiguracionDashboard(empresaId, authentication.getName()));
    }

    @PutMapping("/dashboard")
    public ResponseEntity<DashboardConfigDto> guardarDashboard(@PathVariable Long empresaId,
                                                                Authentication authentication,
                                                                @RequestBody List<String> widgetsActivos) {
        autorizacion.verificar(empresaId, authentication);
        analytics.guardarConfiguracionDashboard(empresaId, authentication.getName(), widgetsActivos);
        return ResponseEntity.ok(analytics.obtenerConfiguracionDashboard(empresaId, authentication.getName()));
    }

    @GetMapping("/reportes-programados")
    public ResponseEntity<List<ReporteProgramadoDto>> listarReportesProgramados(@PathVariable Long empresaId, Authentication authentication) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(analytics.listarReportesProgramados(empresaId));
    }

    @PostMapping("/reportes-programados")
    public ResponseEntity<ReporteProgramadoDto> crearReporteProgramado(@PathVariable Long empresaId,
                                                                        Authentication authentication,
                                                                        @RequestBody ReporteProgramadoRequestDto request) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(analytics.crearReporteProgramado(empresaId, request));
    }

    @DeleteMapping("/reportes-programados/{reporteId}")
    public ResponseEntity<Void> eliminarReporteProgramado(@PathVariable Long empresaId,
                                                          Authentication authentication,
                                                          @PathVariable String reporteId) {
        autorizacion.verificar(empresaId, authentication);
        analytics.eliminarReporteProgramado(empresaId, reporteId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/reportes-programados/{reporteId}/toggle")
    public ResponseEntity<Void> toggleReporteProgramado(@PathVariable Long empresaId,
                                                        Authentication authentication,
                                                        @PathVariable String reporteId,
                                                        @RequestParam boolean activo) {
        autorizacion.verificar(empresaId, authentication);
        analytics.toggleReporteProgramado(empresaId, reporteId, activo);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/serie-facturacion")
    public ResponseEntity<Map<String, List<AnalyticsWidgetDto.DataPoint>>> obtenerSerieFacturacion(
            @PathVariable Long empresaId,
            Authentication authentication,
            @RequestParam(defaultValue = "12") int meses) {
        autorizacion.verificar(empresaId, authentication);
        return ResponseEntity.ok(analytics.obtenerSerieFacturacion(empresaId, meses));
    }

    @GetMapping("/exportar")
    public ResponseEntity<ByteArrayResource> exportarReporte(@PathVariable Long empresaId,
                                                              Authentication authentication,
                                                              @RequestParam String reporte,
                                                              @RequestParam String formato,
                                                              @RequestParam(required = false) LocalDate fechaDesde,
                                                              @RequestParam(required = false) LocalDate fechaHasta,
                                                              @RequestParam(required = false) LocalDate fechaCorte,
                                                              @RequestParam(required = false) String codigoCuenta,
                                                              @RequestParam(required = false) Long centroCostoId,
                                                              @RequestParam(required = false) Long terceroId,
                                                              @RequestParam(required = false) LocalDate fechaComparativa,
                                                              @RequestParam(required = false) LocalDate fechaDesdeComparativa,
                                                              @RequestParam(required = false) LocalDate fechaHastaComparativa) {
        autorizacion.verificar(empresaId, authentication);
        byte[] archivo = exportacion.exportar(empresaId, reporte, formato, fechaDesde, fechaHasta,
                fechaCorte, codigoCuenta, centroCostoId, terceroId, fechaComparativa,
                fechaDesdeComparativa, fechaHastaComparativa);

        String contentType = "xlsx".equalsIgnoreCase(formato)
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                : "application/pdf";
        String extension = "xlsx".equalsIgnoreCase(formato) ? "xlsx" : "pdf";
        String filename = reporte + "_" + LocalDate.now() + "." + extension;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(new ByteArrayResource(archivo));
    }
}