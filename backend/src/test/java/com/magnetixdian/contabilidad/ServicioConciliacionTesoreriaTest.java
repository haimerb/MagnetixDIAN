package com.magnetixdian.contabilidad;

import com.magnetixdian.application.ServicioConciliacion;
import com.magnetixdian.infrastructure.persistence.AsientoContableRepository;
import com.magnetixdian.infrastructure.persistence.ConciliacionRepository;
import com.magnetixdian.infrastructure.persistence.ConciliacionTesoreriaJpa;
import com.magnetixdian.infrastructure.persistence.ConciliacionTesoreriaRepository;
import com.magnetixdian.infrastructure.persistence.DocumentoRadianRepository;
import com.magnetixdian.interfaces.dto.LineaConciliacionTesoreriaDto;
import com.magnetixdian.interfaces.dto.MovimientoTesoreriaDto;
import com.magnetixdian.interfaces.dto.ResultadoConciliacionTesoreriaDto;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ServicioConciliacionTesoreriaTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 3, 15);

    private final DocumentoRadianRepository documentoRepository = mock(DocumentoRadianRepository.class);
    private final AsientoContableRepository asientoRepository = mock(AsientoContableRepository.class);
    private final ConciliacionRepository conciliacionRepository = mock(ConciliacionRepository.class);
    private final ConciliacionTesoreriaRepository conciliacionTesoreriaRepository = mock(ConciliacionTesoreriaRepository.class);

    @Test
    void requiereAccesoABaseDeDatos() {
        ServicioConciliacion servicio = new ServicioConciliacion(documentoRepository, asientoRepository,
                conciliacionRepository, conciliacionTesoreriaRepository);

        assertThrows(IllegalStateException.class,
                () -> servicio.conciliarTesoreria(1L, List.of(movimientoBanco())));
    }

    @Test
    void sinMovimientosDevuelveCeros() {
        ServicioConciliacion servicio = new ServicioConciliacion(documentoRepository, asientoRepository,
                conciliacionRepository, conciliacionTesoreriaRepository);
        servicio.setJdbc(mock(JdbcTemplate.class));

        ResultadoConciliacionTesoreriaDto resultado = servicio.conciliarTesoreria(1L, List.of());

        assertEquals(0, BigDecimal.ZERO.compareTo(resultado.saldoLibro()));
        assertEquals(0, resultado.coincidencias());
        assertTrue(resultado.lineas().isEmpty());
    }

    @Test
    void marcaCoincidenciaEntreLibroYExtracto() throws SQLException {
        ResultSet filaLibro = mock(ResultSet.class);
        when(filaLibro.getDate("fecha")).thenReturn(java.sql.Date.valueOf(FECHA));
        when(filaLibro.getString("cuenta_codigo")).thenReturn("110505");
        when(filaLibro.getString("documento_tipo")).thenReturn("FACTURA");
        when(filaLibro.getLong("documento_id")).thenReturn(5L);
        when(filaLibro.getString("descripcion")).thenReturn("Pago factura");
        when(filaLibro.getBigDecimal("valor")).thenReturn(new BigDecimal("100.00"));

        ServicioConciliacion servicio = new ServicioConciliacion(documentoRepository, asientoRepository,
                conciliacionRepository, conciliacionTesoreriaRepository);
        servicio.setJdbc(jdbcConLibro(filaLibro));

        ResultadoConciliacionTesoreriaDto resultado = servicio.conciliarTesoreria(1L,
                List.of(movimientoBanco()));

        assertEquals(1, resultado.coincidencias());
        assertEquals(1, resultado.lineas().size());
        assertEquals("COINCIDE", resultado.lineas().get(0).estado());
        assertEquals(0, BigDecimal.ZERO.compareTo(resultado.diferencia()));
    }

    @Test
    void detectaDiferenciaCuandoLosValoresNoCoincidan() throws SQLException {
        ServicioConciliacion servicio = new ServicioConciliacion(documentoRepository, asientoRepository,
                conciliacionRepository, conciliacionTesoreriaRepository);
        servicio.setJdbc(jdbcConFilas(filaLibro(5L, "100.00")));

        ResultadoConciliacionTesoreriaDto resultado = servicio.conciliarTesoreria(1L,
                List.of(movimiento("FACTURA-5", "DEBITO", "90.00")));

        assertEquals(0, resultado.coincidencias());
        assertEquals(1, resultado.lineas().size());
        assertEquals("DIFERENCIA", resultado.lineas().get(0).estado());
        assertEquals(0, new BigDecimal("100.00").compareTo(resultado.saldoLibro()));
        assertEquals(0, new BigDecimal("90.00").compareTo(resultado.saldoBanco()));
        assertEquals(0, new BigDecimal("10.00").compareTo(resultado.diferencia()));
    }

    @Test
    void marcaSinExtractoYSinAsientoEnLosLadosFaltantes() throws SQLException {
        ServicioConciliacion servicio = new ServicioConciliacion(documentoRepository, asientoRepository,
                conciliacionRepository, conciliacionTesoreriaRepository);
        servicio.setJdbc(jdbcConFilas(filaLibro(7L, "100.00")));

        ResultadoConciliacionTesoreriaDto resultado = servicio.conciliarTesoreria(1L,
                List.of(movimiento("FACTURA-9", "DEBITO", "50.00")));

        assertEquals(2, resultado.lineas().size());
        LineaConciliacionTesoreriaDto soloLibro = resultado.lineas().stream()
                .filter(l -> "FACTURA-7".equals(l.referencia())).findFirst().orElseThrow();
        LineaConciliacionTesoreriaDto soloBanco = resultado.lineas().stream()
                .filter(l -> "FACTURA-9".equals(l.referencia())).findFirst().orElseThrow();
        assertEquals("SIN_EXTRACTO", soloLibro.estado());
        assertEquals("SIN_ASIENTO", soloBanco.estado());
        assertEquals(0, resultado.coincidencias());
    }

    @Test
    void invierteElSignoDeLosMovimientosCreditoDelBanco() throws SQLException {
        ServicioConciliacion servicio = new ServicioConciliacion(documentoRepository, asientoRepository,
                conciliacionRepository, conciliacionTesoreriaRepository);
        servicio.setJdbc(jdbcConFilas(filaLibro(5L, "100.00")));

        ResultadoConciliacionTesoreriaDto resultado = servicio.conciliarTesoreria(1L,
                List.of(movimiento("FACTURA-5", "CREDITO", "100.00")));

        assertEquals(0, resultado.coincidencias());
        assertEquals(0, new BigDecimal("-100.00").compareTo(resultado.saldoBanco()));
        assertEquals(0, new BigDecimal("200.00").compareTo(resultado.diferencia()));
        assertEquals("DIFERENCIA", resultado.lineas().get(0).estado());
    }

    @Test
    void guardarConciliacionTesoreriaPersisteLineasYRechazaVacio() {
        ServicioConciliacion servicio = new ServicioConciliacion(documentoRepository, asientoRepository,
                conciliacionRepository, conciliacionTesoreriaRepository);

        assertThrows(IllegalArgumentException.class, () -> servicio.guardarConciliacionTesoreria(1L,
                new ResultadoConciliacionTesoreriaDto(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        0, List.of()), List.of()));

        ResultadoConciliacionTesoreriaDto resultado = new ResultadoConciliacionTesoreriaDto(
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("10.00"), 0,
                List.of(new LineaConciliacionTesoreriaDto(FECHA, "FACTURA-5", "110505", "Pago factura",
                        new BigDecimal("100.00"), new BigDecimal("90.00"), "DIFERENCIA")));
        when(conciliacionTesoreriaRepository.saveAndFlush(any(ConciliacionTesoreriaJpa.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ConciliacionTesoreriaJpa guardada = servicio.guardarConciliacionTesoreria(1L, resultado,
                List.of(movimientoBanco()));

        assertEquals(1L, guardada.getEmpresaId().longValue());
        assertEquals(FECHA, guardada.getFechaDesde());
        assertEquals(0, new BigDecimal("10.00").compareTo(guardada.getDiferencia()));
        assertEquals(1, guardada.getLineas().size());
        assertEquals("DIFERENCIA", guardada.getLineas().get(0).getEstado());
    }

    private static ResultSet filaLibro(long documentoId, String valor) throws SQLException {
        ResultSet fila = mock(ResultSet.class);
        when(fila.getDate("fecha")).thenReturn(java.sql.Date.valueOf(FECHA));
        when(fila.getString("cuenta_codigo")).thenReturn("110505");
        when(fila.getString("documento_tipo")).thenReturn("FACTURA");
        when(fila.getLong("documento_id")).thenReturn(documentoId);
        when(fila.getString("descripcion")).thenReturn("Pago factura");
        when(fila.getBigDecimal("valor")).thenReturn(new BigDecimal(valor));
        return fila;
    }

    private static MovimientoTesoreriaDto movimiento(String referencia, String naturaleza, String valor) {
        return new MovimientoTesoreriaDto(FECHA, "110505", "900123456", referencia,
                "Pago factura", naturaleza, new BigDecimal(valor));
    }

    private static JdbcTemplate jdbcConFilas(ResultSet... filas) {
        return new JdbcTemplate() {
            @Override
            public void query(String sql, RowCallbackHandler callback, Object... args) {
                try {
                    for (ResultSet fila : filas) {
                        callback.processRow(fila);
                    }
                } catch (SQLException ex) {
                    throw new IllegalStateException(ex);
                }
            }
        };
    }

    private static JdbcTemplate jdbcConLibro(ResultSet filaLibro) {
        return new JdbcTemplate() {
            @Override
            public void query(String sql, RowCallbackHandler callback, Object... args) {
                try {
                    callback.processRow(filaLibro);
                } catch (SQLException ex) {
                    throw new IllegalStateException(ex);
                }
            }
        };
    }

    private static MovimientoTesoreriaDto movimientoBanco() {
        return new MovimientoTesoreriaDto(FECHA, "110505", "900123456", "FACTURA-5",
                "Pago factura", "DEBITO", new BigDecimal("100.00"));
    }
}
