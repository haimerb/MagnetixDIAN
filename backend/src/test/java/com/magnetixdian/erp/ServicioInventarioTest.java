package com.magnetixdian.erp;

import com.magnetixdian.application.erp.PublicadorEventosErp;
import com.magnetixdian.application.erp.ServicioInventario;
import com.magnetixdian.domain.erp.evento.MovimientoInventarioEvent;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioMovimientoJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioMovimientoRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioSaldoJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpInventarioSaldoRepository;
import com.magnetixdian.interfaces.dto.erp.MovimientoInventarioRequestDto;
import com.magnetixdian.interfaces.dto.erp.TrasladoInventarioRequestDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicioInventarioTest {

    @Mock
    ErpInventarioMovimientoRepository movimientos;
    @Mock
    ErpInventarioSaldoRepository saldos;
    @Mock
    PublicadorEventosErp publicador;
    @InjectMocks
    ServicioInventario servicio;

    @Test
    void entradaCalculaCostoPromedio() {
        ErpInventarioSaldoJpa saldo = new ErpInventarioSaldoJpa();
        saldo.setEmpresaId(1L);
        saldo.setBodega("B1");
        saldo.setProductoId("P1");
        saldo.setExistencia(new BigDecimal("10.0000"));
        saldo.setCostoPromedio(new BigDecimal("100.0000"));
        when(saldos.findByEmpresaIdAndBodegaAndProductoId(1L, "B1", "P1")).thenReturn(Optional.of(saldo));
        when(saldos.save(any())).thenAnswer(i -> i.getArgument(0));
        when(movimientos.save(any())).thenAnswer(i -> {
            ErpInventarioMovimientoJpa m = i.getArgument(0);
            return m;
        });

        var dto = servicio.registrarMovimiento(1L, new MovimientoInventarioRequestDto("ENTRADA", "B1", "P1", "Prod", new BigDecimal("10"), new BigDecimal("200"), LocalDate.now(), "COMPRA", "1", null));

        assertEquals(new BigDecimal("20.0000"), dto.existenciaNueva());
        assertEquals(new BigDecimal("150.0000"), dto.costoPromedio());
        ArgumentCaptor<ErpInventarioSaldoJpa> cap = ArgumentCaptor.forClass(ErpInventarioSaldoJpa.class);
        verify(saldos).save(cap.capture());
        assertEquals(new BigDecimal("150.0000"), cap.getValue().getCostoPromedio());
    }

    @Test
    void registrarMovimientoPublicaEventoDeInventario() {
        ErpInventarioSaldoJpa saldo = new ErpInventarioSaldoJpa();
        saldo.setEmpresaId(1L);
        saldo.setBodega("B1");
        saldo.setProductoId("P1");
        saldo.setExistencia(new BigDecimal("0.0000"));
        saldo.setCostoPromedio(new BigDecimal("0.0000"));
        when(saldos.findByEmpresaIdAndBodegaAndProductoId(1L, "B1", "P1")).thenReturn(Optional.of(saldo));
        when(saldos.save(any())).thenAnswer(i -> i.getArgument(0));
        when(movimientos.save(any())).thenAnswer(i -> i.getArgument(0));

        servicio.registrarMovimiento(1L, new MovimientoInventarioRequestDto("ENTRADA", "B1", "P1", "Prod",
                new BigDecimal("10"), new BigDecimal("200"), LocalDate.of(2026, 3, 15), "COMPRA", "7", null));

        ArgumentCaptor<MovimientoInventarioEvent> captor =
                ArgumentCaptor.forClass(MovimientoInventarioEvent.class);
        verify(publicador).publicar(captor.capture());
        MovimientoInventarioEvent evento = captor.getValue();
        assertEquals(1L, evento.empresaId());
        assertEquals("ENTRADA", evento.tipoMovimiento());
        assertEquals("MOVIMIENTO_INVENTARIO", evento.tipo());
        assertEquals("P1", evento.productoId());
        assertEquals(new BigDecimal("2000.00"), evento.valor());
        assertEquals("COMPRA", evento.referenciaTipo());
        assertEquals("7", evento.referenciaId());
    }

    @Test
    void trasladoMueveExistenciasConCostoPromedioOrigen() {
        Map<String, ErpInventarioSaldoJpa> saldosPorBodega = new HashMap<>();
        saldosPorBodega.put("B1", saldo("B1", "10.0000", "100.0000"));
        when(saldos.findByEmpresaIdAndBodegaAndProductoId(eq(1L), anyString(), eq("P1")))
                .thenAnswer(i -> Optional.ofNullable(saldosPorBodega.get(i.getArgument(1))));
        when(saldos.save(any())).thenAnswer(i -> {
            ErpInventarioSaldoJpa saldo = i.getArgument(0);
            saldosPorBodega.put(saldo.getBodega(), saldo);
            return saldo;
        });
        when(movimientos.save(any())).thenAnswer(i -> i.getArgument(0));

        var dto = servicio.trasladar(1L, new TrasladoInventarioRequestDto(
                "B1", "B2", "P1", "Prod", new BigDecimal("4"), LocalDate.now(), null));

        assertEquals("SALIDA", dto.salida().tipo());
        assertEquals(new BigDecimal("6.0000"), dto.salida().existenciaNueva());
        assertEquals("ENTRADA", dto.entrada().tipo());
        assertEquals(new BigDecimal("4.0000"), dto.entrada().existenciaNueva());
        assertEquals(new BigDecimal("100.0000"), dto.entrada().costoUnitario());
        assertEquals("TRASLADO", dto.entrada().referenciaTipo());
        assertEquals(new BigDecimal("6.0000"), saldosPorBodega.get("B1").getExistencia());
        assertEquals(new BigDecimal("4.0000"), saldosPorBodega.get("B2").getExistencia());
        verify(publicador, times(2)).publicar(any());
    }

    @Test
    void trasladoRechazaMismaBodega() {
        assertThrows(IllegalArgumentException.class, () -> servicio.trasladar(1L,
                new TrasladoInventarioRequestDto("B1", "B1", "P1", null, new BigDecimal("1"), null, null)));
    }

    @Test
    void trasladoRechazaBodegaOrigenSinExistencias() {
        when(saldos.findByEmpresaIdAndBodegaAndProductoId(1L, "B1", "P1")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> servicio.trasladar(1L,
                new TrasladoInventarioRequestDto("B1", "B2", "P1", null, new BigDecimal("1"), null, null)));
    }

    @Test
    void trasladoRechazaCantidadMayorAlSaldoOrigen() {
        ErpInventarioSaldoJpa origen = saldo("B1", "2.0000", "50.0000");
        when(saldos.findByEmpresaIdAndBodegaAndProductoId(eq(1L), anyString(), eq("P1")))
                .thenReturn(Optional.of(origen));

        assertThrows(IllegalArgumentException.class, () -> servicio.trasladar(1L,
                new TrasladoInventarioRequestDto("B1", "B2", "P1", null, new BigDecimal("3"), null, null)));
    }

    private ErpInventarioSaldoJpa saldo(String bodega, String existencia, String costoPromedio) {
        ErpInventarioSaldoJpa saldo = new ErpInventarioSaldoJpa();
        saldo.setEmpresaId(1L);
        saldo.setBodega(bodega);
        saldo.setProductoId("P1");
        saldo.setExistencia(new BigDecimal(existencia));
        saldo.setCostoPromedio(new BigDecimal(costoPromedio));
        return saldo;
    }

    @Test
    void salidaConExistenciaInsuficienteFalla() {
        ErpInventarioSaldoJpa saldo = new ErpInventarioSaldoJpa();
        saldo.setEmpresaId(1L);
        saldo.setBodega("B1");
        saldo.setProductoId("P1");
        saldo.setExistencia(new BigDecimal("2.0000"));
        saldo.setCostoPromedio(new BigDecimal("50.0000"));
        when(saldos.findByEmpresaIdAndBodegaAndProductoId(1L, "B1", "P1")).thenReturn(Optional.of(saldo));

        assertThrows(IllegalArgumentException.class, () -> servicio.registrarMovimiento(1L,
                new MovimientoInventarioRequestDto("SALIDA", "B1", "P1", "Prod", new BigDecimal("3"), null, LocalDate.now(), null, null, null)));
    }
}
