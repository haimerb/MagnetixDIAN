package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.ServicioAsientos;
import com.magnetixdian.application.ServicioConciliacion;
import com.magnetixdian.application.ServicioContabilizacion;
import com.magnetixdian.application.ServicioExportacionReportes;
import com.magnetixdian.application.ServicioReportesContables;
import com.magnetixdian.interfaces.dto.AsientoContableDto;
import com.magnetixdian.interfaces.dto.BalanceComprobacionDto;
import com.magnetixdian.interfaces.dto.ConciliacionLineaDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroComparativoDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroNiifDto;
import com.magnetixdian.interfaces.dto.EstadoResultadosNiifDto;
import com.magnetixdian.interfaces.dto.FlujoEfectivoDto;
import com.magnetixdian.interfaces.dto.MovimientoContableDto;
import com.magnetixdian.interfaces.dto.PaginaDto;
import com.magnetixdian.interfaces.dto.ResultadoConciliacionDto;
import com.magnetixdian.interfaces.dto.SolicitudAsientoDto;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ContabilidadControllerTest {

    @Mock
    private ServicioContabilizacion servicioContabilizacion;
    @Mock
    private ServicioConciliacion servicioConciliacion;
    @Mock
    private ServicioAsientos servicioAsientos;
    @Mock
    private ServicioReportesContables servicioReportes;
    @Mock
    private ServicioExportacionReportes servicioExportacionReportes;
    @Mock
    private AutorizacionEmpresa autorizacion;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ContabilidadController controller = new ContabilidadController(
                servicioContabilizacion, servicioConciliacion, servicioAsientos, servicioReportes,
                servicioExportacionReportes, autorizacion);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void listarAsientos() throws Exception {
        when(servicioContabilizacion.listar(1L)).thenReturn(List.of(new AsientoContableDto(
                20L, 1L, "AS-1-5-CAUSACION", LocalDate.of(2026, 2, 20), "Causación RADIAN",
                "RADIAN", 5L, "CAUSACION", "RADIAN", 5L, "CONTABILIZADO", new BigDecimal("1190.00"),
                new BigDecimal("1190.00"), new BigDecimal("1190.00"), new BigDecimal("190.00"),
                new BigDecimal("50.00"), OffsetDateTime.now(), List.of())));

        mockMvc.perform(get("/api/empresas/1/contabilidad/asientos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value("AS-1-5-CAUSACION"));

        verify(autorizacion).verificar(eq(1L), nullable(Authentication.class));
    }

    @Test
    void buscarAsientoPorOrigen() throws Exception {
        when(servicioContabilizacion.buscarPorOrigen(1L, "FACTURA", 44L, "VENTA"))
                .thenReturn(Optional.of(asientoDto()));

        mockMvc.perform(get("/api/empresas/1/contabilidad/asientos/origen")
                        .param("origen", "FACTURA")
                        .param("origenId", "44")
                        .param("tipoEvento", "VENTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origen").value("FACTURA"))
                .andExpect(jsonPath("$.origenId").value(44));

        verify(autorizacion).verificar(eq(1L), nullable(Authentication.class));
    }

    @Test
    void buscarAsientoPorOrigenSinResultado() throws Exception {
        when(servicioContabilizacion.buscarPorOrigen(1L, "FACTURA", 99L, "VENTA"))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/empresas/1/contabilidad/asientos/origen")
                        .param("origen", "FACTURA")
                        .param("origenId", "99")
                        .param("tipoEvento", "VENTA"))
                .andExpect(status().isNotFound());
    }

    @Test
    void crearAsientoManual() throws Exception {
        when(servicioAsientos.crear(eq(1L), any(SolicitudAsientoDto.class))).thenReturn(asientoDto());

        mockMvc.perform(post("/api/empresas/1/contabilidad/asientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fecha": "2026-03-01",
                                  "descripcion": "Ajuste manual",
                                  "tipoEvento": "AJUSTE",
                                  "lineas": [
                                    {"codigoCuenta": "110505", "debito": 100.00, "credito": 0.00},
                                    {"codigoCuenta": "420505", "debito": 0.00, "credito": 100.00}
                                  ],
                                  "origen": null,
                                  "origenId": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("AS-1-202603-0001"));

        verify(servicioAsientos).crear(eq(1L), any(SolicitudAsientoDto.class));
    }

    @Test
    void reversarAsiento() throws Exception {
        when(servicioAsientos.reversar(1L, 20L)).thenReturn(asientoDto());

        mockMvc.perform(post("/api/empresas/1/contabilidad/asientos/20/reversar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("AS-1-202603-0001"));

        verify(servicioAsientos).reversar(1L, 20L);
    }

    @Test
    void cerrarPeriodo() throws Exception {
        when(servicioAsientos.cerrarPeriodo(1L, 3L)).thenReturn(asientoDto());

        mockMvc.perform(post("/api/empresas/1/contabilidad/periodos/3/cerrar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("AS-1-202603-0001"));

        verify(servicioAsientos).cerrarPeriodo(1L, 3L);
    }

    @Test
    void listarLibroDiarioPaginado() throws Exception {
        when(servicioReportes.libroDiario(1L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                null, null, 0, 20)).thenReturn(
                new PaginaDto<>(List.of(asientoDto()), 0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/libro-diario")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.contenido[0].numero").value("AS-1-202603-0001"));
    }

    @Test
    void consultarBalanceGeneral() throws Exception {
        when(servicioReportes.balanceGeneral(1L, LocalDate.of(2026, 3, 31)))
                .thenReturn(new EstadoFinancieroDto("Balance general", null,
                        LocalDate.of(2026, 3, 31), List.of(), BigDecimal.ZERO.setScale(2)));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/balance-general")
                        .param("fechaCorte", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Balance general"));
    }

    @Test
    void consultarBalanceGeneralNiif() throws Exception {
        when(servicioReportes.balanceGeneralNiif(1L, LocalDate.of(2026, 3, 31)))
                .thenReturn(new EstadoFinancieroNiifDto("Balance general NIIF",
                        LocalDate.of(2026, 3, 31), new BigDecimal("1490.00"),
                        new BigDecimal("190.00"), new BigDecimal("500.00"),
                        new BigDecimal("690.00"), new BigDecimal("800.00"), true,
                        new BigDecimal("1490.00"), BigDecimal.ZERO.setScale(2),
                        new BigDecimal("190.00"), BigDecimal.ZERO.setScale(2), List.of()));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/balance-general-niif")
                        .param("fechaCorte", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivo").value(1490.00))
                .andExpect(jsonPath("$.ecuacionCuadra").value(true));
    }

    @Test
    void consultarBalanceGeneralComparativo() throws Exception {
        when(servicioReportes.balanceGeneralComparativo(1L, null,
                LocalDate.of(2026, 3, 31), null, LocalDate.of(2025, 3, 31)))
                .thenReturn(new EstadoFinancieroComparativoDto("Balance general comparativo",
                        null, LocalDate.of(2026, 3, 31), null, LocalDate.of(2025, 3, 31),
                        List.of(), new BigDecimal("1490.00"), BigDecimal.ZERO.setScale(2)));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/balance-general-comparativo")
                        .param("fechaCorte", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActual").value(1490.00))
                .andExpect(jsonPath("$.totalComparativo").value(0.00));
    }

    @Test
    void consultarEstadoResultadosComparativo() throws Exception {
        when(servicioReportes.estadoResultadosComparativo(1L,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 31)))
                .thenReturn(new EstadoFinancieroComparativoDto("Estado de resultados comparativo",
                        LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                        LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 31),
                        List.of(), new BigDecimal("800.00"), BigDecimal.ZERO.setScale(2)));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/estado-resultados-comparativo")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActual").value(800.00))
                .andExpect(jsonPath("$.totalComparativo").value(0.00));
    }

    @Test
    void consultarLibroMayor() throws Exception {
        when(servicioReportes.libroMayor(1L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                "110505", 7L, 9L, 1, 10)).thenReturn(new PaginaDto<>(
                List.of(new MovimientoContableDto("110505", "Caja", LocalDate.of(2026, 3, 10),
                        "AS-1-202603-0001", "Causación RADIAN", new BigDecimal("1190.00"),
                        BigDecimal.ZERO.setScale(2), new BigDecimal("1190.00"), 7L, 9L)),
                1, 10, 1, 1, false, false));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/libro-mayor")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31")
                        .param("codigoCuenta", "110505")
                        .param("centroCostoId", "7")
                        .param("terceroId", "9")
                        .param("pagina", "1")
                        .param("tamano", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].codigoCuenta").value("110505"))
                .andExpect(jsonPath("$.contenido[0].saldo").value(1190.00));
    }

    @Test
    void consultarAuxiliar() throws Exception {
        when(servicioReportes.auxiliar(1L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                "130505", null, 9L, 0, 20)).thenReturn(new PaginaDto<>(
                List.of(new MovimientoContableDto("130505", "Clientes", LocalDate.of(2026, 3, 10),
                        "AS-1-202603-0001", "Causación RADIAN", new BigDecimal("1190.00"),
                        BigDecimal.ZERO.setScale(2), new BigDecimal("1190.00"), null, 9L)),
                0, 20, 1, 1, true, true));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/auxiliares")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31")
                        .param("codigoCuenta", "130505")
                        .param("terceroId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].nombreCuenta").value("Clientes"));
    }

    @Test
    void consultarBalanceComprobacion() throws Exception {
        when(servicioReportes.balanceComprobacion(1L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(new BalanceComprobacionDto(List.of(), BigDecimal.ZERO.setScale(2),
                        BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2),
                        BigDecimal.ZERO.setScale(2)));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/balance-comprobacion")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDebito").value(0));
    }

    @Test
    void consultarEstadoDeResultados() throws Exception {
        when(servicioReportes.estadoResultados(1L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(new EstadoFinancieroDto("Estado de resultados",
                        LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31), List.of(),
                        new BigDecimal("800.00")));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/estado-resultados")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Estado de resultados"))
                .andExpect(jsonPath("$.total").value(800.00));
    }

    @Test
    void consultarEstadoDeResultadosNiif() throws Exception {
        when(servicioReportes.estadoResultadosNiif(1L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(new EstadoResultadosNiifDto("Estado de resultados NIIF",
                        LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                        new BigDecimal("1000.00"), new BigDecimal("1000.00"),
                        new BigDecimal("400.00"), new BigDecimal("600.00"),
                        new BigDecimal("100.00"), new BigDecimal("500.00"),
                        new BigDecimal("50.00"), new BigDecimal("450.00"), List.of()));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/estado-resultados-niif")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.utilidadBruta").value(600.00))
                .andExpect(jsonPath("$.utilidadOperacional").value(500.00))
                .andExpect(jsonPath("$.resultadoEjercicio").value(450.00));

        verify(autorizacion).verificar(eq(1L), nullable(Authentication.class));
    }

    @Test
    void consultarFlujoDeEfectivo() throws Exception {
        when(servicioReportes.flujoEfectivo(1L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(new FlujoEfectivoDto(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31),
                        List.of(), BigDecimal.ZERO.setScale(2), new BigDecimal("200.00"),
                        new BigDecimal("-200.00")));

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/flujo-efectivo")
                        .param("fechaDesde", "2026-03-01")
                        .param("fechaHasta", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salidas").value(200.00))
                .andExpect(jsonPath("$.neto").value(-200.00));
    }

    @Test
    void exportarReporteContable() throws Exception {
        when(servicioExportacionReportes.exportar(eq(1L), eq("balance-general"), eq("pdf"),
                nullable(LocalDate.class), nullable(LocalDate.class), eq(LocalDate.of(2026, 1, 31)),
                nullable(String.class), nullable(Long.class), nullable(Long.class),
                nullable(LocalDate.class), nullable(LocalDate.class), nullable(LocalDate.class)))
                .thenReturn(new byte[]{'%', 'P', 'D', 'F', '-', '1'});

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/balance-general/export")
                        .param("formato", "pdf")
                        .param("fechaCorte", "2026-01-31"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Type", "application/pdf"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Disposition", "attachment; filename=\"balance-general-1-2026-01-31.pdf\""))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(
                        new byte[]{'%', 'P', 'D', 'F', '-', '1'}));
    }

    @Test
    void exportarReporteComparativoConFechaAnterior() throws Exception {
        when(servicioExportacionReportes.exportar(eq(1L), eq("balance-general-comparativo"), eq("xlsx"),
                nullable(LocalDate.class), nullable(LocalDate.class), eq(LocalDate.of(2026, 1, 31)),
                nullable(String.class), nullable(Long.class), nullable(Long.class),
                eq(LocalDate.of(2025, 1, 31)), nullable(LocalDate.class), nullable(LocalDate.class)))
                .thenReturn(new byte[]{'X', 'L', 'S', 'X'});

        mockMvc.perform(get("/api/empresas/1/contabilidad/reportes/balance-general-comparativo/export")
                        .param("formato", "xlsx")
                        .param("fechaCorte", "2026-01-31")
                        .param("fechaComparativa", "2025-01-31"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Type",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Disposition",
                                "attachment; filename=\"balance-general-comparativo-1-2026-01-31.xlsx\""));
    }

    @Test
    void conciliarDocumentos() throws Exception {
        when(servicioConciliacion.conciliar(1L, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 31), "RECIBIDO", "01"))
                .thenReturn(new ResultadoConciliacionDto(3L, 1L,
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31),
                        1, 1, 0, 0, BigDecimal.ZERO.setScale(2),
                        List.of(new ConciliacionLineaDto(5L, "F-001", 20L, "COINCIDE",
                                "INFO", "TOTAL", new BigDecimal("1190.00"),
                                new BigDecimal("1190.00"), BigDecimal.ZERO.setScale(2), "ok"))));

        mockMvc.perform(post("/api/empresas/1/contabilidad/conciliacion")
                        .param("fechaDesde", "2026-01-01")
                        .param("fechaHasta", "2026-01-31")
                        .param("direccion", "RECIBIDO")
                        .param("tipoDocumento", "01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coincidencias").value(1))
                .andExpect(jsonPath("$.lineas[0].resultado").value("COINCIDE"));
    }

    private static AsientoContableDto asientoDto() {
        return new AsientoContableDto(
                21L, 1L, "AS-1-202603-0001", LocalDate.of(2026, 3, 1), "Ajuste manual",
                null, null, "AJUSTE", "FACTURA", 44L, "CONTABILIZADO", new BigDecimal("100.00"),
                new BigDecimal("100.00"), new BigDecimal("100.00"), BigDecimal.ZERO.setScale(2),
                BigDecimal.ZERO.setScale(2), OffsetDateTime.now(), List.of());
    }
}
