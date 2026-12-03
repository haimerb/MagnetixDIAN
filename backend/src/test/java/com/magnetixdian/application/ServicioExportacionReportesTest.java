package com.magnetixdian.application;

import com.magnetixdian.interfaces.dto.AsientoContableDto;
import com.magnetixdian.interfaces.dto.AsientoContableLineaDto;
import com.magnetixdian.interfaces.dto.BalanceComprobacionDto;
import com.magnetixdian.interfaces.dto.CuentaComparativaDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroComparativoDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroNiifDto;
import com.magnetixdian.interfaces.dto.FlujoEfectivoDto;
import com.magnetixdian.interfaces.dto.GrupoEstadoComparativoDto;
import com.magnetixdian.interfaces.dto.GrupoEstadoDto;
import com.magnetixdian.interfaces.dto.MovimientoContableDto;
import com.magnetixdian.interfaces.dto.PaginaDto;
import com.magnetixdian.interfaces.dto.SaldoCuentaDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioExportacionReportesTest {

    @Mock
    private ServicioReportesContables servicioReportes;

    private ServicioExportacionReportes servicio;

    @BeforeEach
    void setUp() {
        servicio = new ServicioExportacionReportes(servicioReportes);
    }

    @Test
    void exportaLibroDiarioXlsx() {
        when(servicioReportes.libroDiario(eq(1L), any(), any(), isNull(), isNull(), eq(0), eq(200)))
                .thenReturn(pagina(List.of(asiento()), 1));
        byte[] bytes = servicio.exportar(1L, "libro-diario", "xlsx", LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 31), null, null, null, null);
        assertXlsx(bytes);
    }

    @Test
    void exportaLibroDiarioPdf() {
        when(servicioReportes.libroDiario(eq(1L), any(), any(), isNull(), isNull(), eq(0), eq(200)))
                .thenReturn(pagina(List.of(asiento()), 1));
        byte[] bytes = servicio.exportar(1L, "libro-diario", "pdf", LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 31), null, null, null, null);
        assertPdf(bytes);
    }

    @Test
    void exportaLibroMayorXlsxYPdf() {
        when(servicioReportes.libroMayor(eq(1L), any(), any(), eq("110505"), isNull(), isNull(), eq(0), eq(200)))
                .thenReturn(pagina(List.of(movimiento()), 1));
        assertXlsx(servicio.exportar(1L, "libro-mayor", "xlsx", null, null, null, "110505", null, null));
        assertPdf(servicio.exportar(1L, "libro-mayor", "pdf", null, null, null, "110505", null, null));
    }

    @Test
    void exportaAuxiliaresXlsxYPdf() {
        when(servicioReportes.auxiliar(eq(1L), any(), any(), eq("130505"), isNull(), eq(9L), eq(0), eq(200)))
                .thenReturn(pagina(List.of(movimiento()), 1));
        assertXlsx(servicio.exportar(1L, "auxiliares", "xlsx", null, null, null, "130505", null, 9L));
        assertPdf(servicio.exportar(1L, "auxiliares", "pdf", null, null, null, "130505", null, 9L));
    }

    @Test
    void exportaBalanceComprobacionXlsxYPdf() {
        when(servicioReportes.balanceComprobacion(eq(1L), any(), any())).thenReturn(balance());
        assertXlsx(servicio.exportar(1L, "balance-comprobacion", "xlsx", null, null, null, null, null, null));
        assertPdf(servicio.exportar(1L, "balance-comprobacion", "pdf", null, null, null, null, null, null));
    }

    @Test
    void exportaBalanceGeneralXlsxYPdf() {
        when(servicioReportes.balanceGeneral(eq(1L), eq(LocalDate.of(2026, 1, 31)))).thenReturn(estado("Balance general"));
        assertXlsx(servicio.exportar(1L, "balance-general", "xlsx", null, null, LocalDate.of(2026, 1, 31), null, null, null));
        assertPdf(servicio.exportar(1L, "balance-general", "pdf", null, null, LocalDate.of(2026, 1, 31), null, null, null));
    }

    @Test
    void exportaBalanceGeneralNiifXlsxYPdf() {
        when(servicioReportes.balanceGeneralNiif(eq(1L), eq(LocalDate.of(2026, 1, 31))))
                .thenReturn(estadoNiif());
        assertXlsx(servicio.exportar(1L, "balance-general-niif", "xlsx", null, null,
                LocalDate.of(2026, 1, 31), null, null, null));
        assertPdf(servicio.exportar(1L, "balance-general-niif", "pdf", null, null,
                LocalDate.of(2026, 1, 31), null, null, null));
    }

    @Test
    void exportaBalanceGeneralComparativoXlsxYPdf() {
        when(servicioReportes.balanceGeneralComparativo(eq(1L), isNull(), eq(LocalDate.of(2026, 1, 31)),
                isNull(), eq(LocalDate.of(2025, 1, 31)))).thenReturn(estadoComparativo());
        assertXlsx(servicio.exportar(1L, "balance-general-comparativo", "xlsx", null, null,
                LocalDate.of(2026, 1, 31), null, null, null));
        assertPdf(servicio.exportar(1L, "balance-general-comparativo", "pdf", null, null,
                LocalDate.of(2026, 1, 31), null, null, null));
    }

    @Test
    void exportaEstadoResultadosComparativoXlsxYPdf() {
        when(servicioReportes.estadoResultadosComparativo(eq(1L), eq(LocalDate.of(2026, 1, 1)),
                eq(LocalDate.of(2026, 1, 31)), eq(LocalDate.of(2025, 1, 1)),
                eq(LocalDate.of(2025, 1, 31)))).thenReturn(estadoComparativo());
        assertXlsx(servicio.exportar(1L, "estado-resultados-comparativo", "xlsx",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null, null, null));
        assertPdf(servicio.exportar(1L, "estado-resultados-comparativo", "pdf",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null, null, null));
    }

    @Test
    void exportaEstadoResultadosXlsxYPdf() {
        when(servicioReportes.estadoResultados(eq(1L), any(), any())).thenReturn(estado("Estado de resultados"));
        assertXlsx(servicio.exportar(1L, "estado-resultados", "xlsx", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null, null, null));
        assertPdf(servicio.exportar(1L, "estado-resultados", "pdf", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null, null, null));
    }

    @Test
    void exportaFlujoEfectivoXlsxYPdf() {
        when(servicioReportes.flujoEfectivo(eq(1L), any(), any())).thenReturn(flujo());
        assertXlsx(servicio.exportar(1L, "flujo-efectivo", "xlsx", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null, null, null));
        assertPdf(servicio.exportar(1L, "flujo-efectivo", "pdf", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null, null, null));
    }

    @Test
    void formatoInvalidoLanzaExcepcion() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> servicio.exportar(1L, "libro-diario", "csv", null, null, null, null, null, null));
        assertTrue(ex.getMessage().contains("Formato no soportado"));
    }

    @Test
    void reporteInvalidoLanzaExcepcion() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> servicio.exportar(1L, "inexistente", "xlsx", null, null, null, null, null, null));
        assertTrue(ex.getMessage().contains("Reporte no soportado"));
    }

    @Test
    void recorreTodasLasPaginas() {
        MovimientoContableDto m1 = movimiento();
        MovimientoContableDto m2 = new MovimientoContableDto("110505", "Caja", LocalDate.of(2026, 1, 2),
                "AS-2", "Otro", BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.TEN, null, null);
        when(servicioReportes.libroMayor(eq(1L), any(), any(), isNull(), isNull(), isNull(), eq(0), eq(200)))
                .thenReturn(new PaginaDto<>(List.of(m1), 0, 200, 2, 2, true, false));
        when(servicioReportes.libroMayor(eq(1L), any(), any(), isNull(), isNull(), isNull(), eq(1), eq(200)))
                .thenReturn(new PaginaDto<>(List.of(m2), 1, 200, 2, 2, false, true));

        byte[] bytes = servicio.exportar(1L, "libro-mayor", "xlsx", null, null, null, null, null, null);
        assertXlsx(bytes);
    }

    private static void assertXlsx(byte[] bytes) {
        assertTrue(bytes != null && bytes.length > 4);
        assertEquals('P', bytes[0]);
        assertEquals('K', bytes[1]);
    }

    private static void assertPdf(byte[] bytes) {
        assertTrue(bytes != null && bytes.length > 4);
        assertArrayEquals(new byte[]{'%', 'P', 'D', 'F'}, new byte[]{bytes[0], bytes[1], bytes[2], bytes[3]});
    }

    private static <T> PaginaDto<T> pagina(List<T> contenido, int totalPaginas) {
        return new PaginaDto<>(contenido, 0, 200, contenido.size(), totalPaginas, true, totalPaginas <= 1);
    }

    private static AsientoContableDto asiento() {
        return new AsientoContableDto(1L, 1L, "AS-1", LocalDate.of(2026, 1, 10), "Desc", "DOC", 1L,
                "MANUAL", "MANUAL", 1L, "CONTABILIZADO", new BigDecimal("100.00"), new BigDecimal("100.00"),
                new BigDecimal("100.00"), BigDecimal.ZERO, BigDecimal.ZERO, null,
                List.of(new AsientoContableLineaDto(1L, "110505", "Caja", "Linea", new BigDecimal("100.00"), BigDecimal.ZERO)));
    }

    private static MovimientoContableDto movimiento() {
        return new MovimientoContableDto("110505", "Caja", LocalDate.of(2026, 1, 10), "AS-1", "Desc",
                new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("100.00"), 1L, 2L);
    }

    private static BalanceComprobacionDto balance() {
        SaldoCuentaDto cuenta = new SaldoCuentaDto("110505", "Caja", "ACTIVO", "DEUDORA",
                BigDecimal.ZERO, new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("100.00"));
        return new BalanceComprobacionDto(List.of(cuenta), BigDecimal.ZERO, new BigDecimal("100.00"),
                BigDecimal.ZERO, new BigDecimal("100.00"));
    }

    private static EstadoFinancieroDto estado(String titulo) {
        SaldoCuentaDto cuenta = new SaldoCuentaDto("110505", "Caja", "ACTIVO", "DEUDORA",
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100.00"));
        GrupoEstadoDto grupo = new GrupoEstadoDto("Activos", List.of(cuenta), new BigDecimal("100.00"));
        return new EstadoFinancieroDto(titulo, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31),
                List.of(grupo), new BigDecimal("100.00"));
    }

    private static EstadoFinancieroNiifDto estadoNiif() {
        SaldoCuentaDto cuenta = new SaldoCuentaDto("110505", "Caja", "ACTIVO", "DEUDORA",
                BigDecimal.ZERO, new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("100.00"));
        GrupoEstadoDto grupo = new GrupoEstadoDto("Activo corriente", List.of(cuenta), new BigDecimal("100.00"));
        return new EstadoFinancieroNiifDto("Balance general NIIF", LocalDate.of(2026, 1, 31),
                new BigDecimal("100.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("100.00"),
                BigDecimal.ZERO, true, new BigDecimal("100.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, List.of(grupo));
    }

    private static EstadoFinancieroComparativoDto estadoComparativo() {
        CuentaComparativaDto cuenta = new CuentaComparativaDto("110505", "Caja",
                new BigDecimal("100.00"), new BigDecimal("80.00"));
        GrupoEstadoComparativoDto grupo = new GrupoEstadoComparativoDto("Activo corriente",
                List.of(cuenta), new BigDecimal("100.00"), new BigDecimal("80.00"));
        return new EstadoFinancieroComparativoDto("Balance general comparativo",
                LocalDate.of(2026, 1, 31), LocalDate.of(2026, 1, 31),
                LocalDate.of(2025, 1, 31), LocalDate.of(2025, 1, 31),
                List.of(grupo), new BigDecimal("100.00"), new BigDecimal("80.00"));
    }

    private static FlujoEfectivoDto flujo() {
        return new FlujoEfectivoDto(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31),
                List.of(movimiento()), new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("100.00"));
    }
}
