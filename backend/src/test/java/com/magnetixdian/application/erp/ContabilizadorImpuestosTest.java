package com.magnetixdian.application.erp;

import com.magnetixdian.application.ServicioAsientos;
import com.magnetixdian.application.ServicioAsientosPendientes;
import com.magnetixdian.domain.contabilidad.PlanCuentas;
import com.magnetixdian.domain.erp.evento.ImpuestoCausadoEvent;
import com.magnetixdian.interfaces.dto.SolicitudAsientoDto;
import com.magnetixdian.interfaces.dto.SolicitudLineaAsientoDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContabilizadorImpuestosTest {

    @Mock
    private ServicioAsientos servicioAsientos;
    @Mock
    private ServicioAsientosPendientes pendientes;

    private ContabilizadorImpuestos contabilizador;

    @BeforeEach
    void setUp() {
        contabilizador = new ContabilizadorImpuestos(servicioAsientos, pendientes);
    }

    @Test
    void contabilizaIvaGeneradoFactura() {
        when(servicioAsientos.crear(anyLong(), any(SolicitudAsientoDto.class))).thenReturn(null);

        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 100L, "01", "IVA", "FACTURA", 5L, 10L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("1000000.00"), new BigDecimal("0.1900"),
                new BigDecimal("190000.00"), OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        ArgumentCaptor<SolicitudAsientoDto> captor = ArgumentCaptor.forClass(SolicitudAsientoDto.class);
        verify(servicioAsientos).crear(anyLong(), captor.capture());

        SolicitudAsientoDto asiento = captor.getValue();
        assertEquals("IVA_GENERADO", asiento.tipoEvento());
        assertEquals("IMPUESTO", asiento.origen());
        assertEquals(100L, asiento.origenId());
        assertEquals(2, asiento.lineas().size());

        List<SolicitudLineaAsientoDto> lineas = asiento.lineas();
        SolicitudLineaAsientoDto debito = lineas.stream().filter(l -> l.debito().compareTo(BigDecimal.ZERO) > 0).findFirst().orElseThrow();
        SolicitudLineaAsientoDto credito = lineas.stream().filter(l -> l.credito().compareTo(BigDecimal.ZERO) > 0).findFirst().orElseThrow();

        assertEquals(PlanCuentas.CLIENTES, debito.codigoCuenta());
        assertEquals(PlanCuentas.IVA_GENERADO, credito.codigoCuenta());
        assertEquals(0, new BigDecimal("190000.00").compareTo(debito.debito()));
        assertEquals(0, new BigDecimal("190000.00").compareTo(credito.credito()));
    }

    @Test
    void contabilizaIvaDescontableCompra() {
        when(servicioAsientos.crear(anyLong(), any(SolicitudAsientoDto.class))).thenReturn(null);

        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 101L, "01", "IVA", "COMPRA", 7L, 20L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("500000.00"), new BigDecimal("0.1900"),
                new BigDecimal("95000.00"), OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        ArgumentCaptor<SolicitudAsientoDto> captor = ArgumentCaptor.forClass(SolicitudAsientoDto.class);
        verify(servicioAsientos).crear(anyLong(), captor.capture());

        SolicitudAsientoDto asiento = captor.getValue();
        assertEquals("IVA_DESCONTABLE", asiento.tipoEvento());

        List<SolicitudLineaAsientoDto> lineas = asiento.lineas();
        SolicitudLineaAsientoDto debito = lineas.stream().filter(l -> l.debito().compareTo(BigDecimal.ZERO) > 0).findFirst().orElseThrow();
        SolicitudLineaAsientoDto credito = lineas.stream().filter(l -> l.credito().compareTo(BigDecimal.ZERO) > 0).findFirst().orElseThrow();

        assertEquals(PlanCuentas.IVA_DESCONTABLE, debito.codigoCuenta());
        assertEquals(PlanCuentas.PROVEEDORES, credito.codigoCuenta());
        assertEquals(0, new BigDecimal("95000.00").compareTo(debito.debito()));
        assertEquals(0, new BigDecimal("95000.00").compareTo(credito.credito()));
    }

    @Test
    void contabilizaRetencionFuente() {
        when(servicioAsientos.crear(anyLong(), any(SolicitudAsientoDto.class))).thenReturn(null);

        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 102L, "05", "RETENCION", "FACTURA", 5L, 10L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("1000000.00"), new BigDecimal("0.0250"),
                new BigDecimal("25000.00"), OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        ArgumentCaptor<SolicitudAsientoDto> captor = ArgumentCaptor.forClass(SolicitudAsientoDto.class);
        verify(servicioAsientos).crear(anyLong(), captor.capture());

        SolicitudAsientoDto asiento = captor.getValue();
        assertEquals("RETENCION_FUENTE", asiento.tipoEvento());

        List<SolicitudLineaAsientoDto> lineas = asiento.lineas();
        assertEquals(2, lineas.size());

        SolicitudLineaAsientoDto retencion = lineas.stream()
                .filter(l -> PlanCuentas.RETENCION_FUENTE.equals(l.codigoCuenta())).findFirst().orElseThrow();
        SolicitudLineaAsientoDto cliente = lineas.stream()
                .filter(l -> PlanCuentas.CLIENTES.equals(l.codigoCuenta())).findFirst().orElseThrow();

        assertEquals(0, new BigDecimal("25000.00").compareTo(retencion.credito()));
        assertEquals(0, new BigDecimal("25000.00").compareTo(cliente.debito()));
    }

    @Test
    void contabilizaRetencionIva() {
        when(servicioAsientos.crear(anyLong(), any(SolicitudAsientoDto.class))).thenReturn(null);

        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 103L, "06", "RETENCION_IVA", "COMPRA", 7L, 20L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("500000.00"), new BigDecimal("0.1500"),
                new BigDecimal("75000.00"), OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        ArgumentCaptor<SolicitudAsientoDto> captor = ArgumentCaptor.forClass(SolicitudAsientoDto.class);
        verify(servicioAsientos).crear(anyLong(), captor.capture());

        SolicitudAsientoDto asiento = captor.getValue();
        assertEquals("RETENCION_IVA", asiento.tipoEvento());

        List<SolicitudLineaAsientoDto> lineas = asiento.lineas();
        SolicitudLineaAsientoDto retencion = lineas.stream()
                .filter(l -> PlanCuentas.RETENCIONES.equals(l.codigoCuenta())).findFirst().orElseThrow();
        SolicitudLineaAsientoDto proveedor = lineas.stream()
                .filter(l -> PlanCuentas.PROVEEDORES.equals(l.codigoCuenta())).findFirst().orElseThrow();

        assertEquals(0, new BigDecimal("75000.00").compareTo(retencion.credito()));
        assertEquals(0, new BigDecimal("75000.00").compareTo(proveedor.debito()));
    }

    @Test
    void contabilizaRetencionIca() {
        when(servicioAsientos.crear(anyLong(), any(SolicitudAsientoDto.class))).thenReturn(null);

        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 104L, "07", "RETENCION_ICA", "FACTURA", 5L, 10L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("1000000.00"), new BigDecimal("0.0100"),
                new BigDecimal("10000.00"), OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        ArgumentCaptor<SolicitudAsientoDto> captor = ArgumentCaptor.forClass(SolicitudAsientoDto.class);
        verify(servicioAsientos).crear(anyLong(), captor.capture());

        SolicitudAsientoDto asiento = captor.getValue();
        assertEquals("RETENCION_ICA", asiento.tipoEvento());

        List<SolicitudLineaAsientoDto> lineas = asiento.lineas();
        SolicitudLineaAsientoDto retencion = lineas.stream()
                .filter(l -> PlanCuentas.RETENCIONES.equals(l.codigoCuenta())).findFirst().orElseThrow();
        SolicitudLineaAsientoDto cliente = lineas.stream()
                .filter(l -> PlanCuentas.CLIENTES.equals(l.codigoCuenta())).findFirst().orElseThrow();

        assertEquals(0, new BigDecimal("10000.00").compareTo(retencion.credito()));
        assertEquals(0, new BigDecimal("10000.00").compareTo(cliente.debito()));
    }

    @Test
    void noContabilizaSiValorCero() {
        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 105L, "01", "IVA", "FACTURA", 5L, 10L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("1000000.00"), new BigDecimal("0.1900"),
                BigDecimal.ZERO, OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        verify(servicioAsientos, never()).crear(anyLong(), any(SolicitudAsientoDto.class));
    }

    @Test
    void noContabilizaImpuestoNoSoportado() {
        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 106L, "99", "OTRO", "FACTURA", 5L, 10L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("1000000.00"), new BigDecimal("0.1900"),
                new BigDecimal("190000.00"), OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        verify(servicioAsientos, never()).crear(anyLong(), any(SolicitudAsientoDto.class));
    }

    @Test
    void registraPendienteSiFallaContabilizacion() {
        when(servicioAsientos.crear(anyLong(), any(SolicitudAsientoDto.class)))
                .thenThrow(new RuntimeException("Periodo cerrado"));

        ImpuestoCausadoEvent evento = new ImpuestoCausadoEvent(
                1L, 107L, "01", "IVA", "FACTURA", 5L, 10L,
                "2026-03", LocalDate.of(2026, 3, 15),
                new BigDecimal("1000000.00"), new BigDecimal("0.1900"),
                new BigDecimal("190000.00"), OffsetDateTime.now());

        contabilizador.contabilizarImpuestoCausado(evento);

        verify(pendientes).registrar(anyLong(), any(SolicitudAsientoDto.class), anyString());
    }
}