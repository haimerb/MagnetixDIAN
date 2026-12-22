package com.magnetixdian.contabilidad;

import com.magnetixdian.application.AuditoriaService;
import com.magnetixdian.application.ServicioPeriodos;
import com.magnetixdian.application.ValidadorPeriodoAbierto;
import com.magnetixdian.infrastructure.persistence.PeriodoContableJpa;
import com.magnetixdian.infrastructure.persistence.PeriodoContableRepository;
import com.magnetixdian.interfaces.dto.PeriodoContableDto;
import com.magnetixdian.interfaces.dto.SolicitudPeriodoDto;
import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServicioPeriodosTest {

    private static final Long EMPRESA = 1L;
    private static final int ANIO = 2026;
    private static final int MES = 11;

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final AuditoriaService auditoria = mock(AuditoriaService.class);

    private ServicioPeriodos servicio() {
        return new ServicioPeriodos(jdbc, auditoria);
    }

    private SolicitudPeriodoDto solicitud() {
        return new SolicitudPeriodoDto(ANIO, MES,
                LocalDate.of(ANIO, MES, 1), LocalDate.of(ANIO, MES, 30));
    }

    // ==================== ValidadorPeriodoAbierto ====================

    @Test
    void validadorAceptaDatosIncompletos() {
        PeriodoContableRepository repo = mock(PeriodoContableRepository.class);
        ValidadorPeriodoAbierto validador = new ValidadorPeriodoAbierto(repo);
        validador.verificar(null, LocalDate.of(2026, 1, 10));
        validador.verificar(EMPRESA, null);
        validador.verificar(null, null);
    }

    @Test
    void validadorAceptaCuandoNoHayPeriodoDefinido() {
        PeriodoContableRepository repo = mock(PeriodoContableRepository.class);
        when(repo.findVigentePorFecha(EMPRESA, LocalDate.of(2026, 1, 10))).thenReturn(Optional.empty());
        new ValidadorPeriodoAbierto(repo).verificar(EMPRESA, LocalDate.of(2026, 1, 10));
    }

    @Test
    void validadorAceptaPeriodoAbierto() {
        PeriodoContableRepository repo = mock(PeriodoContableRepository.class);
        when(repo.findVigentePorFecha(EMPRESA, LocalDate.of(2026, 1, 10)))
                .thenReturn(Optional.of(periodo("ABIERTO")));
        new ValidadorPeriodoAbierto(repo).verificar(EMPRESA, LocalDate.of(2026, 1, 10));
    }

    @Test
    void validadorRechazaPeriodoCerrado() {
        PeriodoContableRepository repo = mock(PeriodoContableRepository.class);
        LocalDate fecha = LocalDate.of(2026, 1, 10);
        when(repo.findVigentePorFecha(EMPRESA, fecha)).thenReturn(Optional.of(periodo("CERRADO")));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new ValidadorPeriodoAbierto(repo).verificar(EMPRESA, fecha));
        assertTrue(ex.getMessage().contains("está cerrado"));
    }

    // ==================== ServicioPeriodos.crear ====================

    @Test
    void crearRechazaSolicitudNulaOCamposFaltantes() {
        assertThrows(IllegalArgumentException.class, () -> servicio().crear(EMPRESA, null));
        assertThrows(IllegalArgumentException.class, () -> servicio().crear(EMPRESA,
                new SolicitudPeriodoDto(null, MES, LocalDate.of(ANIO, MES, 1), LocalDate.of(ANIO, MES, 30))));
        assertThrows(IllegalArgumentException.class, () -> servicio().crear(EMPRESA,
                new SolicitudPeriodoDto(ANIO, 0, LocalDate.of(ANIO, 1, 1), LocalDate.of(ANIO, 1, 30))));
        assertThrows(IllegalArgumentException.class, () -> servicio().crear(EMPRESA,
                new SolicitudPeriodoDto(ANIO, 13, LocalDate.of(ANIO, 1, 1), LocalDate.of(ANIO, 1, 30))));
        assertThrows(IllegalArgumentException.class, () -> servicio().crear(EMPRESA,
                new SolicitudPeriodoDto(ANIO, MES, LocalDate.of(ANIO, MES, 30), LocalDate.of(ANIO, MES, 1))));
    }

    @Test
    void crearRechazaReaperturaDePeriodoCerrado() {
        when(jdbc.queryForObject(anyString(), eq(String.class), eq(EMPRESA), eq(ANIO), eq(MES)))
                .thenReturn("CERRADO");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> servicio().crear(EMPRESA, solicitud()));
        assertEquals("El periodo contable ya está cerrado y no se puede reabrir.", ex.getMessage());
        verify(auditoria).registrarEnEmpresa(eq(EMPRESA), any(), eq("PERIODO_REAPERTURA_RECHAZADA"),
                eq("periodo_contable"), eq((Long) null), anyString());
    }

    @Test
    void crearCreaPeriodoAbiertoCuandoNoExiste() {
        when(jdbc.queryForObject(anyString(), eq(String.class), eq(EMPRESA), eq(ANIO), eq(MES)))
                .thenThrow(new EmptyResultDataAccessException(1));
        when(jdbc.queryForObject(anyString(), any(RowMapper.class), eq(EMPRESA), eq(ANIO), eq(MES)))
                .thenReturn(new PeriodoContableDto(9L, ANIO, MES,
                        LocalDate.of(ANIO, MES, 1), LocalDate.of(ANIO, MES, 30), "ABIERTO"));

        PeriodoContableDto resultado = servicio().crear(EMPRESA, solicitud());

        assertNotNull(resultado);
        assertEquals("ABIERTO", resultado.estado());
        verify(jdbc).update(anyString(), eq(EMPRESA), eq(ANIO), eq(MES), any(), any());
    }

    // ==================== ServicioPeriodos.cerrarPeriodo ====================

    @Test
    void cerrarPeriodoActualizaEstadoYAudita() {
        when(jdbc.queryForObject(anyString(), eq(String.class), eq(EMPRESA), eq(ANIO), eq(MES)))
                .thenReturn("ABIERTO");

        servicio().cerrarPeriodo(EMPRESA, ANIO, MES);

        verify(jdbc).update(anyString(), eq(EMPRESA), eq(ANIO), eq(MES));
        verify(auditoria).registrarEnEmpresa(eq(EMPRESA), any(), eq("PERIODO_CERRADO"),
                eq("periodo_contable"), eq((Long) null), anyString());
    }

    @Test
    void cerrarPeriodoYaCerradoLanzaExcepcion() {
        when(jdbc.queryForObject(anyString(), eq(String.class), eq(EMPRESA), eq(ANIO), eq(MES)))
                .thenReturn("CERRADO");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> servicio().cerrarPeriodo(EMPRESA, ANIO, MES));
        assertEquals("El periodo contable ya está cerrado.", ex.getMessage());
        verify(auditoria).registrarEnEmpresa(eq(EMPRESA), any(), eq("PERIODO_YA_CERRADO"),
                eq("periodo_contable"), eq((Long) null), anyString());
    }

    // ==================== ServicioPeriodos.generarAsientoReapertura ====================

    @Test
    void reaperturaGeneraNumeroYSumaTotales() {
        when(jdbc.query(anyString(), any(RowMapper.class), eq(EMPRESA), eq(5L), eq(5L)))
                .thenReturn(List.<Object[]>of(
                        new Object[]{new BigDecimal("100.00"), new BigDecimal("80.00")},
                        new Object[]{new BigDecimal("20.00"), new BigDecimal("40.00")}));

        var asiento = servicio().generarAsientoReapertura(EMPRESA, 5L, 6L);

        assertEquals("REA-6-006", asiento.numeroAsiento());
        assertEquals(new BigDecimal("120.00"), asiento.debito());
        assertEquals(new BigDecimal("120.00"), asiento.credito());
        verify(auditoria).registrarEnEmpresa(eq(EMPRESA), any(), eq("ASIENTO_REAPERTURA"),
                eq("asiento_contable"), eq((Long) null), anyString());
    }

    private static PeriodoContableJpa periodo(String estado) {
        PeriodoContableJpa p = new PeriodoContableJpa();
        p.setId(7L);
        p.setAnio(2026);
        p.setMes(1);
        p.setEstado(estado);
        return p;
    }
}
