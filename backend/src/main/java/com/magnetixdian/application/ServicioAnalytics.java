package com.magnetixdian.application;

import com.magnetixdian.interfaces.dto.ArApAgingDto;
import com.magnetixdian.interfaces.dto.ArApAgingDto.AgingBucket;
import com.magnetixdian.interfaces.dto.ArApAgingDto.AgingLine;
import com.magnetixdian.infrastructure.persistence.AsientoContableJpa;
import com.magnetixdian.infrastructure.persistence.AsientoContableLineaJpa;
import com.magnetixdian.infrastructure.persistence.AsientoContableRepository;
import com.magnetixdian.infrastructure.persistence.CuentaContableJpa;
import com.magnetixdian.infrastructure.persistence.CuentaContableRepository;
import com.magnetixdian.infrastructure.persistence.AlertaAnalyticsRepository;
import com.magnetixdian.infrastructure.persistence.EmpresaConfigRepository;
import com.magnetixdian.infrastructure.persistence.EmpresaRepository;
import com.magnetixdian.infrastructure.persistence.RefreshTokenRepository;
import com.magnetixdian.infrastructure.persistence.UsuarioEmpresaRepository;
import com.magnetixdian.infrastructure.persistence.UsuarioRepository;
import com.magnetixdian.interfaces.dto.AnalyticsKpiDto;
import com.magnetixdian.interfaces.dto.AnalyticsWidgetDto;
import com.magnetixdian.interfaces.dto.DashboardConfigDto;
import com.magnetixdian.interfaces.dto.ReporteProgramadoDto;
import com.magnetixdian.interfaces.dto.ReporteProgramadoRequestDto;
import com.magnetixdian.interfaces.dto.AnalyticsDrillDownDto;
import com.magnetixdian.interfaces.dto.AnalyticsComparativoDto;
import com.magnetixdian.interfaces.dto.AnalyticsAlertaDto;
import com.magnetixdian.interfaces.dto.AnalyticsAlertaRequestDto;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
@EnableScheduling
public class ServicioAnalytics {

    private final AsientoContableRepository asientoRepository;
    private final CuentaContableRepository cuentaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioEmpresaRepository usuarioEmpresaRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmpresaConfigRepository empresaConfigRepository;
    private final ServicioArApAging servicioArApAging;
    private final ServicioReportesContables servicioReportes;
    private final AuthService authService;
    private final AlertaAnalyticsRepository alertaRepository;

    public ServicioAnalytics(AsientoContableRepository asientoRepository,
                             CuentaContableRepository cuentaRepository,
                             EmpresaRepository empresaRepository,
                             UsuarioRepository usuarioRepository,
                             UsuarioEmpresaRepository usuarioEmpresaRepository,
                             RefreshTokenRepository refreshTokenRepository,
                             EmpresaConfigRepository empresaConfigRepository,
                             ServicioArApAging servicioArApAging,
                             ServicioReportesContables servicioReportes,
                             AuthService authService,
                             AlertaAnalyticsRepository alertaRepository) {
        this.asientoRepository = asientoRepository;
        this.cuentaRepository = cuentaRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioEmpresaRepository = usuarioEmpresaRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.empresaConfigRepository = empresaConfigRepository;
        this.servicioArApAging = servicioArApAging;
        this.servicioReportes = servicioReportes;
        this.authService = authService;
        this.alertaRepository = alertaRepository;
    }

    // ===== KPIs DEL DASHBOARD =====

    public List<AnalyticsKpiDto> obtenerKpisDashboard(Long empresaId) {
        List<AnalyticsKpiDto> kpis = new ArrayList<>();

        // 1. Facturación del mes actual
        BigDecimal facturacionMes = obtenerFacturacionMesActual(empresaId);
        kpis.add(new AnalyticsKpiDto("facturacion_mes", "Facturación mes", facturacionMes,
                "COP", "chart-line", "#22c55e", "vs mes anterior: " + calcularVariacionMensual(empresaId), "facturacion_mes", List.of()));

        // 2. Cuentas por cobrar (AR)
        BigDecimal totalAR = obtenerTotalCuentasPorCobrar(empresaId);
        kpis.add(new AnalyticsKpiDto("cuentas_cobrar", "Cuentas por cobrar", totalAR,
                "COP", "credit-card", "#3b82f6", obtenerVencidosAR(empresaId) + " vencidos", "cuentas_cobrar", List.of()));

        // 3. Cuentas por pagar (AP)
        BigDecimal totalAP = obtenerTotalCuentasPorPagar(empresaId);
        kpis.add(new AnalyticsKpiDto("cuentas_pagar", "Cuentas por pagar", totalAP,
                "COP", "receipt", "#f59e0b", obtenerVencidosAP(empresaId) + " por vencer", "cuentas_pagar", List.of()));

        // 4. Flujo de caja neto (últimos 30 días)
        BigDecimal flujoNeto = obtenerFlujoCajaNeto(empresaId, 30);
        kpis.add(new AnalyticsKpiDto("flujo_caja_neto", "Flujo caja neto (30d)", flujoNeto,
                "COP", "arrow-up-down", flujoNeto.compareTo(BigDecimal.ZERO) >= 0 ? "#22c55e" : "#ef4444", null, "flujo_caja_neto", List.of()));

        // 5. Facturas pendientes DIAN
        long facturasPendientesDian = obtenerFacturasPendientesDian(empresaId);
        kpis.add(new AnalyticsKpiDto("facturas_pendientes_dian", "Facturas pendientes DIAN", BigDecimal.valueOf(facturasPendientesDian),
                "UND", "cloud-upload", "#8b5cf6", facturasPendientesDian > 0 ? "Requiere atención" : "Al día", "facturas_pendientes_dian", List.of()));

        // 6. Usuarios activos
        long usuariosActivos = obtenerUsuariosActivos(empresaId);
        kpis.add(new AnalyticsKpiDto("usuarios_activos", "Usuarios activos", BigDecimal.valueOf(usuariosActivos),
                "UND", "users", "#6366f1", null, "usuarios_activos", List.of()));

        // 7. Saldo bancario consolidado
        BigDecimal saldoBancario = obtenerSaldoBancarioConsolidado(empresaId);
        kpis.add(new AnalyticsKpiDto("saldo_bancario", "Saldo bancario", saldoBancario,
                "COP", "bank", saldoBancario.compareTo(BigDecimal.ZERO) >= 0 ? "#22c55e" : "#ef4444", null, "saldo_bancario", List.of()));

        // 8. IVA generado vs IVA pagado
        Map<String, BigDecimal> iva = obtenerIvaGeneradoPagado(empresaId);
        kpis.add(new AnalyticsKpiDto("iva_generado", "IVA generado", iva.get("generado"),
                "COP", "file-text", "#3b82f6", "IVA por pagar: " + iva.get("porPagar"), "iva_generado", List.of()));
        kpis.add(new AnalyticsKpiDto("iva_pagado", "IVA pagado", iva.get("pagado"),
                "COP", "check-circle", "#22c55e", null, "iva_pagado", List.of()));

        return kpis;
    }

    private BigDecimal obtenerFacturacionMesActual(Long empresaId) {
        LocalDate inicioMes = LocalDate.now().withDayOfMonth(1);
        LocalDate finMes = inicioMes.plusMonths(1).minusDays(1);
        // Usar reporte existente
        return servicioReportes.estadoResultados(empresaId, inicioMes, finMes).total();
    }

    private String calcularVariacionMensual(Long empresaId) {
        LocalDate mesActual = LocalDate.now().withDayOfMonth(1);
        LocalDate mesAnterior = mesActual.minusMonths(1);
        LocalDate finMesAnterior = mesActual.minusDays(1);

        BigDecimal actual = servicioReportes.estadoResultados(empresaId, mesActual, LocalDate.now()).total();
        BigDecimal anterior = servicioReportes.estadoResultados(empresaId, mesAnterior, finMesAnterior).total();

        if (anterior.compareTo(BigDecimal.ZERO) == 0) return "N/A";
        BigDecimal variacion = actual.subtract(anterior).divide(anterior, 2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
        return variacion.compareTo(BigDecimal.ZERO) >= 0 ? "+" + variacion + "%" : variacion + "%";
    }

    private BigDecimal obtenerTotalCuentasPorCobrar(Long empresaId) {
        ArApAgingDto aging = servicioArApAging.arApAging(empresaId);
        return aging.ar().stream()
                .map(AgingLine::saldoPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String obtenerVencidosAR(Long empresaId) {
        ArApAgingDto aging = servicioArApAging.arApAging(empresaId);
        long vencidos = aging.ar().stream()
                .filter(l -> l.fechaVencimiento() != null && l.fechaVencimiento().isBefore(LocalDate.now()))
                .count();
        return vencidos + " facturas";
    }

    private BigDecimal obtenerTotalCuentasPorPagar(Long empresaId) {
        ArApAgingDto aging = servicioArApAging.arApAging(empresaId);
        return aging.ap().stream()
                .map(AgingLine::saldoPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String obtenerVencidosAP(Long empresaId) {
        ArApAgingDto aging = servicioArApAging.arApAging(empresaId);
        long porVencer = aging.ap().stream()
                .filter(l -> l.fechaVencimiento() != null && l.fechaVencimiento().isBefore(LocalDate.now().plusDays(30)))
                .count();
        return porVencer + " facturas";
    }

    private BigDecimal obtenerFlujoCajaNeto(Long empresaId, int dias) {
        LocalDate desde = LocalDate.now().minusDays(dias);
        LocalDate hasta = LocalDate.now();
        return servicioReportes.flujoEfectivo(empresaId, desde, hasta).neto();
    }

    private long obtenerFacturasPendientesDian(Long empresaId) {
        // Simplificado - contar facturas en estado distinto a ACEPTADO
        return asientoRepository.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream()
                .filter(a -> "GENERADO".equals(a.getEstado()) || "ENVIADO".equals(a.getEstado()))
                .count();
    }

    private long obtenerUsuariosActivos(Long empresaId) {
        return usuarioEmpresaRepository.findByEmpresaId(empresaId).size();
    }

    private BigDecimal obtenerSaldoBancarioConsolidado(Long empresaId) {
        // Requiere ServicioTesoreria - simplificado
        return BigDecimal.ZERO;
    }

    private Map<String, BigDecimal> obtenerIvaGeneradoPagado(Long empresaId) {
        Map<String, BigDecimal> resultado = new HashMap<>();
        resultado.put("generado", BigDecimal.ZERO);
        resultado.put("pagado", BigDecimal.ZERO);
        resultado.put("porPagar", BigDecimal.ZERO);
        // TODO: Implementar consulta real de causaciones de IVA
        return resultado;
    }

    // ===== WIDGETS PERSONALIZABLES =====

    public List<AnalyticsWidgetDto> obtenerWidgetsDisponibles() {
        return List.of(
                new AnalyticsWidgetDto("kpi_facturacion", "Facturación mensual", "KPI", "chart-line", true, Map.of()),
                new AnalyticsWidgetDto("kpi_cuentas_cobrar", "Cuentas por cobrar", "KPI", "credit-card", true, Map.of()),
                new AnalyticsWidgetDto("kpi_cuentas_pagar", "Cuentas por pagar", "KPI", "receipt", true, Map.of()),
                new AnalyticsWidgetDto("kpi_flujo_caja", "Flujo de caja neto", "KPI", "arrow-up-down", true, Map.of("dias", 30)),
                new AnalyticsWidgetDto("grafico_facturacion", "Facturación 12 meses", "CHART", "bar-chart", true, Map.of("meses", 12)),
                new AnalyticsWidgetDto("grafico_ar_ap", "AR/AP Aging", "CHART", "bar-chart", true, Map.of()),
                new AnalyticsWidgetDto("grafico_flujo_caja", "Flujo de caja 90 días", "CHART", "line-chart", true, Map.of("dias", 90)),
                new AnalyticsWidgetDto("tabla_facturas_pendientes", "Facturas pendientes DIAN", "TABLE", "cloud-upload", true, Map.of("limite", 10)),
                new AnalyticsWidgetDto("tabla_usuarios", "Usuarios por empresa", "TABLE", "users", true, Map.of()),
                new AnalyticsWidgetDto("kpi_iva", "IVA generado vs pagado", "KPI", "file-text", true, Map.of())
        );
    }

    public DashboardConfigDto obtenerConfiguracionDashboard(Long empresaId, String username) {
        String clave = "dashboard_config_" + username;
        Optional<String> guardada = empresaConfigRepository.findByEmpresaIdAndClave(empresaId, clave).map(c -> c.getValor());

        List<String> widgetsActivos;
        if (guardada.isPresent()) {
            try {
                widgetsActivos = List.of(guardada.get().split(","));
            } catch (Exception e) {
                widgetsActivos = obtenerWidgetsPorDefecto();
            }
        } else {
            widgetsActivos = obtenerWidgetsPorDefecto();
        }

        return new DashboardConfigDto(widgetsActivos, obtenerWidgetsDisponibles());
    }

    public void guardarConfiguracionDashboard(Long empresaId, String username, List<String> widgetsActivos) {
        String clave = "dashboard_config_" + username;
        empresaConfigRepository.findByEmpresaIdAndClave(empresaId, clave)
                .ifPresentOrElse(
                        c -> c.setValor(String.join(",", widgetsActivos)),
                        () -> empresaConfigRepository.save(
                                new com.magnetixdian.infrastructure.persistence.EmpresaConfigJpa(empresaId, clave, String.join(",", widgetsActivos), "JSON", "Configuración dashboard usuario"))
                );
    }

    private List<String> obtenerWidgetsPorDefecto() {
        return List.of("kpi_facturacion", "kpi_cuentas_cobrar", "kpi_cuentas_pagar", "kpi_flujo_caja",
                "grafico_facturacion", "grafico_ar_ap", "tabla_facturas_pendientes");
    }

    // ===== REPORTES PROGRAMADOS =====

    public List<ReporteProgramadoDto> listarReportesProgramados(Long empresaId) {
        String clave = "reportes_programados";
        Optional<String> guardada = empresaConfigRepository.findByEmpresaIdAndClave(empresaId, clave).map(c -> c.getValor());
        if (guardada.isEmpty()) return List.of();

        try {
            return List.of(new com.fasterxml.jackson.databind.ObjectMapper().readValue(guardada.get(),
                    com.fasterxml.jackson.databind.type.TypeFactory.defaultInstance().constructCollectionType(List.class, ReporteProgramadoDto.class)));
        } catch (Exception e) {
            return List.of();
        }
    }

    public ReporteProgramadoDto crearReporteProgramado(Long empresaId, ReporteProgramadoRequestDto request) {
        List<ReporteProgramadoDto> existentes = new ArrayList<>(listarReportesProgramados(empresaId));
        ReporteProgramadoDto nuevo = new ReporteProgramadoDto(
                java.util.UUID.randomUUID().toString(),
                request.nombre(),
                request.reporte(),
                request.formato(),
                request.frecuencia(),
                request.diaSemana(),
                request.diaMes(),
                request.hora(),
                request.destinatarios(),
                request.filtros(),
                true,
                LocalDateTime.now(),
                null
        );
        existentes.add(nuevo);
        guardarReportesProgramados(empresaId, existentes);
        return nuevo;
    }

    public void eliminarReporteProgramado(Long empresaId, String reporteId) {
        List<ReporteProgramadoDto> existentes = new ArrayList<>(listarReportesProgramados(empresaId));
        existentes.removeIf(r -> r.id().equals(reporteId));
        guardarReportesProgramados(empresaId, existentes);
    }

    public void toggleReporteProgramado(Long empresaId, String reporteId, boolean activo) {
        List<ReporteProgramadoDto> existentes = new ArrayList<>(listarReportesProgramados(empresaId));
        for (int i = 0; i < existentes.size(); i++) {
            if (existentes.get(i).id().equals(reporteId)) {
                ReporteProgramadoDto r = existentes.get(i);
                existentes.set(i, new ReporteProgramadoDto(r.id(), r.nombre(), r.reporte(), r.formato(),
                        r.frecuencia(), r.diaSemana(), r.diaMes(), r.hora(), r.destinatarios(),
                        r.filtros(), activo, r.creadoEn(), r.ultimaEjecucion()));
                break;
            }
        }
        guardarReportesProgramados(empresaId, existentes);
    }

    private void guardarReportesProgramados(Long empresaId, List<ReporteProgramadoDto> reportes) {
        try {
            String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(reportes);
            String clave = "reportes_programados";
            empresaConfigRepository.findByEmpresaIdAndClave(empresaId, clave)
                    .ifPresentOrElse(
                            c -> c.setValor(json),
                            () -> empresaConfigRepository.save(
                                    new com.magnetixdian.infrastructure.persistence.EmpresaConfigJpa(empresaId, clave, json, "JSON", "Reportes programados"))
                    );
        } catch (Exception e) {
            throw new IllegalStateException("Error guardando reportes programados", e);
        }
    }

    // Ejecutar reportes programados - cada hora
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void ejecutarReportesProgramados() {
        List<com.magnetixdian.infrastructure.persistence.EmpresaJpa> empresas = empresaRepository.findAll();
        LocalDateTime ahora = LocalDateTime.now();

        for (var empresa : empresas) {
            List<ReporteProgramadoDto> reportes = listarReportesProgramados(empresa.getId());
            for (ReporteProgramadoDto reporte : reportes) {
                if (!reporte.activo()) continue;
                if (debeEjecutar(reporte, ahora)) {
                    try {
                        ejecutarReporte(empresa.getId(), reporte);
                        // Actualizar última ejecución
                        List<ReporteProgramadoDto> actualizados = new ArrayList<>(reportes);
                        for (int i = 0; i < actualizados.size(); i++) {
                            if (actualizados.get(i).id().equals(reporte.id())) {
                                actualizados.set(i, new ReporteProgramadoDto(
                                        actualizados.get(i).id(), actualizados.get(i).nombre(),
                                        actualizados.get(i).reporte(), actualizados.get(i).formato(),
                                        actualizados.get(i).frecuencia(), actualizados.get(i).diaSemana(),
                                        actualizados.get(i).diaMes(), actualizados.get(i).hora(),
                                        actualizados.get(i).destinatarios(), actualizados.get(i).filtros(),
                                        actualizados.get(i).activo(), actualizados.get(i).creadoEn(),
                                        ahora
                                ));
                                break;
                            }
                        }
                        guardarReportesProgramados(empresa.getId(), actualizados);
                    } catch (Exception e) {
                        // Log error but continue
                    }
                }
            }
        }
    }

    private boolean debeEjecutar(ReporteProgramadoDto reporte, LocalDateTime ahora) {
        // Frecuencia: DIARIA, SEMANAL, MENSUAL
        if ("DIARIA".equals(reporte.frecuencia())) {
            return reporte.ultimaEjecucion() == null ||
                    reporte.ultimaEjecucion().toLocalDate().isBefore(ahora.toLocalDate());
        }
        if ("SEMANAL".equals(reporte.frecuencia())) {
            int diaSemanaEsperado = reporte.diaSemana() != null ? reporte.diaSemana() : 1; // Lunes por defecto
            if (reporte.ultimaEjecucion() == null) return ahora.getDayOfWeek().getValue() == diaSemanaEsperado;
            return reporte.ultimaEjecucion().toLocalDate().plusWeeks(1).isBefore(ahora.toLocalDate()) ||
                    (reporte.ultimaEjecucion().toLocalDate().isBefore(ahora.toLocalDate()) &&
                            ahora.getDayOfWeek().getValue() == diaSemanaEsperado);
        }
        if ("MENSUAL".equals(reporte.frecuencia())) {
            int diaMesEsperado = reporte.diaMes() != null ? reporte.diaMes() : 1;
            if (reporte.ultimaEjecucion() == null) return ahora.getDayOfMonth() == diaMesEsperado;
            return reporte.ultimaEjecucion().toLocalDate().plusMonths(1).isBefore(ahora.toLocalDate()) ||
                    (reporte.ultimaEjecucion().toLocalDate().isBefore(ahora.toLocalDate()) &&
                            ahora.getDayOfMonth() == diaMesEsperado);
        }
        return false;
    }

    private void ejecutarReporte(Long empresaId, ReporteProgramadoDto reporte) {
        // Generar reporte usando ServicioExportacionReportes
        // Enviar por email a destinatarios
        // TODO: Implementar envío de email con adjunto
    }

    // ===== SERIE TEMPORAL PARA GRÁFICOS =====

    public Map<String, List<AnalyticsWidgetDto.DataPoint>> obtenerSerieFacturacion(Long empresaId, int meses) {
        Map<String, List<AnalyticsWidgetDto.DataPoint>> series = new HashMap<>();
        LocalDate fin = LocalDate.now().withDayOfMonth(1).plusMonths(1).minusDays(1);
        LocalDate inicio = fin.minusMonths(meses - 1);

        List<AnalyticsWidgetDto.DataPoint> facturacion = new ArrayList<>();
        List<AnalyticsWidgetDto.DataPoint> cobros = new ArrayList<>();
        List<AnalyticsWidgetDto.DataPoint> pagos = new ArrayList<>();

        LocalDate actual = inicio.withDayOfMonth(1);
        while (!actual.isAfter(fin)) {
            LocalDate finMes = actual.plusMonths(1).minusDays(1);
            BigDecimal fact = servicioReportes.estadoResultados(empresaId, actual, finMes).total();
            facturacion.add(new AnalyticsWidgetDto.DataPoint(actual.toString(), fact));

            // Obtener AR/AP del mes - usar variables finales para lambdas
            final LocalDate actualFinal = actual;
            final LocalDate finMesFinal = finMes;
            ArApAgingDto aging = servicioArApAging.arApAging(empresaId);
            BigDecimal totalAR = aging.ar().stream()
                    .filter(l -> l.fechaVencimiento() != null &&
                            !l.fechaVencimiento().isBefore(actualFinal) &&
                            !l.fechaVencimiento().isAfter(finMesFinal))
                    .map(AgingLine::saldoPendiente)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            cobros.add(new AnalyticsWidgetDto.DataPoint(actual.toString(), totalAR));

            BigDecimal totalAP = aging.ap().stream()
                    .filter(l -> l.fechaVencimiento() != null &&
                            !l.fechaVencimiento().isBefore(actualFinal) &&
                            !l.fechaVencimiento().isAfter(finMesFinal))
                    .map(AgingLine::saldoPendiente)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            pagos.add(new AnalyticsWidgetDto.DataPoint(actual.toString(), totalAP));

            actual = actual.plusMonths(1);
        }

        series.put("facturacion", facturacion);
        series.put("cuentas_cobrar", cobros);
        series.put("cuentas_pagar", pagos);
        return series;
    }

    // ===== DATOS COMPARATIVOS (ACTUAL VS ANTERIOR) =====

    public AnalyticsComparativoDto obtenerComparativo(Long empresaId, String metricaId,
                                                      LocalDate fechaDesdeActual, LocalDate fechaHastaActual,
                                                      LocalDate fechaDesdeAnterior, LocalDate fechaHastaAnterior) {
        BigDecimal valorActual = obtenerValorMetrica(empresaId, metricaId, fechaDesdeActual, fechaHastaActual);
        BigDecimal valorAnterior = obtenerValorMetrica(empresaId, metricaId, fechaDesdeAnterior, fechaHastaAnterior);

        BigDecimal variacionAbsoluta = valorActual.subtract(valorAnterior);
        BigDecimal variacionPorcentual = valorAnterior.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : valorActual.subtract(valorAnterior).divide(valorAnterior, 2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));

        List<AnalyticsComparativoDto.PuntoSerie> serieActual = obtenerSerieMetrica(empresaId, metricaId, fechaDesdeActual, fechaHastaActual);
        List<AnalyticsComparativoDto.PuntoSerie> serieAnterior = obtenerSerieMetrica(empresaId, metricaId, fechaDesdeAnterior, fechaHastaAnterior);

        return new AnalyticsComparativoDto(
                metricaId, obtenerNombreMetrica(metricaId),
                fechaDesdeActual, fechaHastaActual, fechaDesdeAnterior, fechaHastaAnterior,
                valorActual, valorAnterior, variacionAbsoluta, variacionPorcentual,
                serieActual, serieAnterior
        );
    }

    private BigDecimal obtenerValorMetrica(Long empresaId, String metricaId, LocalDate desde, LocalDate hasta) {
        return switch (metricaId) {
            case "facturacion_mes" -> servicioReportes.estadoResultados(empresaId, LocalDate.now().withDayOfMonth(1), LocalDate.now().withDayOfMonth(1).plusMonths(1).minusDays(1)).total();
            case "cuentas_cobrar" -> obtenerTotalCuentasPorCobrar(empresaId);
            case "cuentas_pagar" -> obtenerTotalCuentasPorPagar(empresaId);
            case "flujo_caja_neto" -> obtenerFlujoCajaNeto(empresaId, 30);
            case "iva_generado" -> obtenerIvaGeneradoPagado(empresaId).get("generado");
            default -> BigDecimal.ZERO;
        };
    }

    private String obtenerNombreMetrica(String metricaId) {
        return switch (metricaId) {
            case "facturacion_mes" -> "Facturación mes";
            case "cuentas_cobrar" -> "Cuentas por cobrar";
            case "cuentas_pagar" -> "Cuentas por pagar";
            case "flujo_caja_neto" -> "Flujo caja neto";
            case "iva_generado" -> "IVA generado";
            default -> metricaId;
        };
    }

    private List<AnalyticsComparativoDto.PuntoSerie> obtenerSerieMetrica(Long empresaId, String metricaId, LocalDate desde, LocalDate hasta) {
        // Simplificado: retorna serie mensual
        List<AnalyticsComparativoDto.PuntoSerie> serie = new ArrayList<>();
        LocalDate actual = LocalDate.now().withDayOfMonth(1).minusMonths(5);
        while (!actual.isAfter(LocalDate.now().withDayOfMonth(1).plusMonths(1).minusDays(1))) {
            BigDecimal valor = obtenerValorMetrica(empresaId, metricaId, actual.withDayOfMonth(1), actual.plusMonths(1).minusDays(1));
            serie.add(new AnalyticsComparativoDto.PuntoSerie(actual, valor));
            actual = actual.plusMonths(1);
        }
        return serie;
    }

    // ===== DRILL-DOWN DETALLE =====

    public AnalyticsDrillDownDto obtenerDrillDown(Long empresaId, String kpiId, LocalDate fechaDesde, LocalDate fechaHasta) {
        List<AnalyticsDrillDownDto.DetalleItem> items = switch (kpiId) {
            case "facturacion_mes" -> obtenerDetalleFacturacion(empresaId, fechaDesde, fechaHasta);
            case "cuentas_cobrar" -> obtenerDetalleCuentasPorCobrar(empresaId, fechaDesde, fechaHasta);
            case "cuentas_pagar" -> obtenerDetalleCuentasPorPagar(empresaId, fechaDesde, fechaHasta);
            case "flujo_caja_neto" -> obtenerDetalleFlujoCaja(empresaId, fechaDesde, fechaHasta);
            case "iva_generado" -> obtenerDetalleIva(empresaId, fechaDesde, fechaHasta);
            default -> List.of();
        };

        BigDecimal valorTotal = items.stream().map(AnalyticsDrillDownDto.DetalleItem::valor).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AnalyticsDrillDownDto(
                kpiId, obtenerNombreMetrica(kpiId), valorTotal, obtenerUnidad(kpiId),
                fechaDesde, fechaHasta, items
        );
    }

    private List<AnalyticsDrillDownDto.DetalleItem> obtenerDetalleFacturacion(Long empresaId, LocalDate desde, LocalDate hasta) {
        return asientoRepository.findByEmpresaIdAndFechaBetween(empresaId, desde, hasta).stream()
                .filter(a -> "CONTABILIZADO".equals(a.getEstado()) || "APROBADO".equals(a.getEstado()))
                .map(a -> new AnalyticsDrillDownDto.DetalleItem(
                        a.getId().toString(),
                        a.getNumero() + " - " + a.getDescripcion(),
                        a.getValorTotal(),
                        "COP",
                        "Factura " + a.getTipoEvento(),
                        a.getFecha(),
                        "FACTURACION"
                ))
                .collect(Collectors.toList());
    }

    private List<AnalyticsDrillDownDto.DetalleItem> obtenerDetalleCuentasPorCobrar(Long empresaId, LocalDate desde, LocalDate hasta) {
        var aging = servicioArApAging.arApAging(empresaId);
        return aging.ar().stream()
                .filter(l -> l.fechaVencimiento() != null && !l.fechaVencimiento().isBefore(desde) && !l.fechaVencimiento().isAfter(hasta))
                .map(l -> new AnalyticsDrillDownDto.DetalleItem(
                        l.id().toString(),
                        l.numero() + " - " + l.terceroNombre(),
                        l.saldoPendiente(),
                        "COP",
                        "Factura por cobrar",
                        l.fechaVencimiento(),
                        "CUENTAS_COBRAR"
                ))
                .collect(Collectors.toList());
    }

    private List<AnalyticsDrillDownDto.DetalleItem> obtenerDetalleCuentasPorPagar(Long empresaId, LocalDate desde, LocalDate hasta) {
        var aging = servicioArApAging.arApAging(empresaId);
        return aging.ap().stream()
                .filter(l -> l.fechaVencimiento() != null && !l.fechaVencimiento().isBefore(desde) && !l.fechaVencimiento().isAfter(hasta))
                .map(l -> new AnalyticsDrillDownDto.DetalleItem(
                        l.id().toString(),
                        l.numero() + " - " + l.terceroNombre(),
                        l.saldoPendiente(),
                        "COP",
                        "Factura por pagar",
                        l.fechaVencimiento(),
                        "CUENTAS_PAGAR"
                ))
                .collect(Collectors.toList());
    }

    private List<AnalyticsDrillDownDto.DetalleItem> obtenerDetalleFlujoCaja(Long empresaId, LocalDate desde, LocalDate hasta) {
        return servicioReportes.flujoEfectivo(empresaId, desde, hasta).movimientos().stream()
                .map(m -> new AnalyticsDrillDownDto.DetalleItem(
                        m.asientoId().toString(),
                        m.descripcion() + " - " + m.codigoCuenta(),
                        m.debito().subtract(m.credito()),
                        "COP",
                        m.descripcion(),
                        m.fecha(),
                        "FLUJO_CAJA"
                ))
                .collect(Collectors.toList());
    }

    private List<AnalyticsDrillDownDto.DetalleItem> obtenerDetalleIva(Long empresaId, LocalDate desde, LocalDate hasta) {
        // Simplificado - usar causaciones de IVA
        return List.of();
    }

    // ===== ALERTAS / UMBRALES =====

    public List<AnalyticsAlertaDto> obtenerAlertas(Long empresaId) {
        return alertaRepository.findByEmpresaId(empresaId).stream()
                .map(a -> new AnalyticsAlertaDto(
                        a.getId().toString(), a.getKpiId(), a.getKpiNombre(),
                        a.getTipo(), a.getUmbral(), a.getOperador(),
                        obtenerValorMetrica(empresaId, a.getKpiId(), LocalDate.now().minusDays(30), LocalDate.now()),
                        a.getSeveridad(), a.getMensaje(), a.getActiva(),
                        a.getCreadaEn(), a.getUltimaActivacion(), a.getDestinatarios()
                ))
                .collect(Collectors.toList());
    }

    public AnalyticsAlertaDto crearAlerta(Long empresaId, AnalyticsAlertaRequestDto request) {
        var alerta = new com.magnetixdian.infrastructure.persistence.AlertaAnalyticsJpa();
        alerta.setEmpresaId(empresaId);
        alerta.setKpiId(request.kpiId());
        alerta.setKpiNombre(obtenerNombreMetrica(request.kpiId()));
        alerta.setTipo(request.tipo());
        alerta.setUmbral(request.umbral());
        alerta.setOperador(request.operador());
        alerta.setSeveridad(request.severidad());
        alerta.setMensaje(request.mensaje());
        alerta.setActiva(true);
        alerta.setDestinatarios(request.destinatarios());
        alerta.setCreadaEn(OffsetDateTime.now());
        alerta = alertaRepository.save(alerta);

        return new AnalyticsAlertaDto(
                alerta.getId().toString(), alerta.getKpiId(), alerta.getKpiNombre(),
                alerta.getTipo(), alerta.getUmbral(), alerta.getOperador(),
                obtenerValorMetrica(empresaId, alerta.getKpiId(), LocalDate.now().minusDays(30), LocalDate.now()),
                alerta.getSeveridad(), alerta.getMensaje(), alerta.getActiva(),
                alerta.getCreadaEn(), alerta.getUltimaActivacion(), alerta.getDestinatarios()
        );
    }

    public void eliminarAlerta(Long alertaId) {
        alertaRepository.deleteById(alertaId);
    }

    public void toggleAlerta(Long alertaId, boolean activa) {
        alertaRepository.findById(alertaId).ifPresent(a -> {
            a.setActiva(activa);
            alertaRepository.save(a);
        });
    }

    private String obtenerUnidad(String kpiId) {
        return switch (kpiId) {
            case "facturacion_mes", "cuentas_cobrar", "cuentas_pagar", "flujo_caja_neto", "iva_generado", "iva_pagado" -> "COP";
            case "usuarios_activos" -> "UND";
            default -> "UND";
        };
    }
}