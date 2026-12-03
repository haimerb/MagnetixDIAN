package com.magnetixdian.erp;

import com.magnetixdian.application.erp.PublicadorEventosErp;
import com.magnetixdian.application.erp.ServicioVentas;
import com.magnetixdian.domain.erp.evento.VentaAprobadaEvent;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpOrdenVentaRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPedidoJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPedidoRepository;
import com.magnetixdian.interfaces.dto.erp.PedidoRequestDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicioVentasTest {

    @Mock
    ErpOrdenVentaRepository ordenes;
    @Mock
    ErpPedidoRepository pedidos;
    @Mock
    PublicadorEventosErp publicador;
    @InjectMocks
    ServicioVentas servicio;

    @Test
    void crearPedidoValidaTotal() {
        assertThrows(IllegalArgumentException.class, () -> servicio.crearPedido(1L,
                new PedidoRequestDto("P1", null, "C1", "Cliente", LocalDate.now(), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("-1"), null)));
    }

    @Test
    void aprobarPedidoPublicaEventoDeVenta() {
        ErpPedidoJpa pedido = pedidoAprobado();
        pedido.setEstado("BORRADOR");
        when(pedidos.findByIdAndEmpresaId(10L, 1L)).thenReturn(Optional.of(pedido));
        when(pedidos.save(any())).thenAnswer(i -> i.getArgument(0));

        servicio.aprobarPedido(1L, 10L);

        ArgumentCaptor<VentaAprobadaEvent> captor = ArgumentCaptor.forClass(VentaAprobadaEvent.class);
        verify(publicador).publicar(captor.capture());
        VentaAprobadaEvent evento = captor.getValue();
        assertEquals(1L, evento.empresaId());
        assertEquals(10L, evento.pedidoId());
        assertEquals("PED-1", evento.numero());
        assertEquals(new BigDecimal("100"), evento.subtotal());
        assertEquals(new BigDecimal("19"), evento.impuestos());
        assertEquals(new BigDecimal("119"), evento.total());
    }

    @Test
    void aprobarPedidoYaAprobadoNoPublicaEvento() {
        when(pedidos.findByIdAndEmpresaId(10L, 1L)).thenReturn(Optional.of(pedidoAprobado()));

        servicio.aprobarPedido(1L, 10L);

        verify(publicador, never()).publicar(any());
    }

    @Test
    void vincularFacturaDianPersisteReferencia() {
        ErpPedidoJpa pedido = pedidoAprobado();
        when(pedidos.findByIdAndEmpresaIdForUpdate(10L, 1L)).thenReturn(Optional.of(pedido));
        when(pedidos.save(any())).thenAnswer(i -> i.getArgument(0));

        var dto = servicio.vincularFacturaDian(1L, 10L, "FV 0002");

        assertEquals("FV 0002", dto.facturaDianId());
        verify(pedidos).save(pedido);
    }

    @Test
    void vincularFacturaDianEsIdempotente() {
        ErpPedidoJpa pedido = pedidoAprobado();
        pedido.setFacturaDianId("FV 0002");
        when(pedidos.findByIdAndEmpresaIdForUpdate(10L, 1L)).thenReturn(Optional.of(pedido));

        var dto = servicio.vincularFacturaDian(1L, 10L, "FV 0002");

        assertEquals("FV 0002", dto.facturaDianId());
        verify(pedidos, never()).save(any());
    }

    @Test
    void vincularFacturaDianRechazaOtraFactura() {
        ErpPedidoJpa pedido = pedidoAprobado();
        pedido.setFacturaDianId("FV 0001");
        when(pedidos.findByIdAndEmpresaIdForUpdate(10L, 1L)).thenReturn(Optional.of(pedido));

        assertThrows(IllegalStateException.class,
                () -> servicio.vincularFacturaDian(1L, 10L, "FV 0002"));
    }

    @Test
    void vincularFacturaDianRequierePedidoAprobado() {
        ErpPedidoJpa pedido = pedidoAprobado();
        pedido.setEstado("BORRADOR");
        when(pedidos.findByIdAndEmpresaIdForUpdate(10L, 1L)).thenReturn(Optional.of(pedido));

        assertThrows(IllegalStateException.class,
                () -> servicio.vincularFacturaDian(1L, 10L, "FV 0002"));
    }

    private ErpPedidoJpa pedidoAprobado() {
        ErpPedidoJpa pedido = new ErpPedidoJpa();
        pedido.setId(10L);
        pedido.setEmpresaId(1L);
        pedido.setNumero("PED-1");
        pedido.setClienteNombre("Cliente");
        pedido.setFecha(LocalDate.now());
        pedido.setEstado("APROBADO");
        pedido.setSubtotal(new BigDecimal("100"));
        pedido.setImpuestos(new BigDecimal("19"));
        pedido.setTotal(new BigDecimal("119"));
        return pedido;
    }
}
