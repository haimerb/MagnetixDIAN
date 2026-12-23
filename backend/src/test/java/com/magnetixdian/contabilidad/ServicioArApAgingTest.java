package com.magnetixdian.contabilidad;

import com.magnetixdian.application.ServicioArApAging;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCobroClienteJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpCobroClienteRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPagoProveedorJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpPagoProveedorRepository;
import com.magnetixdian.infrastructure.persistence.FacturaJpa;
import com.magnetixdian.infrastructure.persistence.FacturaPorPagarJpa;
import com.magnetixdian.infrastructure.persistence.FacturaPorPagarRepository;
import com.magnetixdian.infrastructure.persistence.FacturaRepository;
import com.magnetixdian.infrastructure.persistence.PagoFacturaJpa;
import com.magnetixdian.infrastructure.persistence.PagoFacturaPorPagarJpa;
import com.magnetixdian.infrastructure.persistence.PagoFacturaPorPagarRepository;
import com.magnetixdian.infrastructure.persistence.PagoFacturaRepository;
import com.magnetixdian.interfaces.dto.ArApAgingDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verificación del criterio "cartera y tesorería conciliadas" (Epic B):
 * el aging de cartera AR/AP clasifica por edad de mora, descuenta pagos
 * (internos y ERP), excluye estados no vigentes y cuadra los totales por bucket.
 */
class ServicioArApAgingTest {

    private static final Long EMPRESA = 1L;
    private final LocalDate hoy = LocalDate.now();

    private final FacturaRepository facturaRepository = mock(FacturaRepository.class);
    private final FacturaPorPagarRepository facturaPorPagarRepository = mock(FacturaPorPagarRepository.class);
    private final PagoFacturaRepository pagoFacturaRepository = mock(PagoFacturaRepository.class);
    private final PagoFacturaPorPagarRepository pagoFacturaPorPagarRepository = mock(PagoFacturaPorPagarRepository.class);
    private final ErpCobroClienteRepository erpCobroClienteRepository = mock(ErpCobroClienteRepository.class);
    private final ErpPagoProveedorRepository erpPagoProveedorRepository = mock(ErpPagoProveedorRepository.class);

    private final Map<Long, List<PagoFacturaJpa>> pagosPorFactura = new HashMap<>();
    private final Map<Long, List<ErpCobroClienteJpa>> cobrosPorFactura = new HashMap<>();
    private final Map<Long, List<PagoFacturaPorPagarJpa>> pagosPorPagar = new HashMap<>();
    private final Map<Long, List<ErpPagoProveedorJpa>> pagosProveedor = new HashMap<>();

    private ServicioArApAging servicio;

    @BeforeEach
    void setUp() {
        servicio = new ServicioArApAging(facturaRepository, facturaPorPagarRepository,
                pagoFacturaRepository, pagoFacturaPorPagarRepository,
                erpCobroClienteRepository, erpPagoProveedorRepository);
        when(pagoFacturaRepository.findByFacturaId(anyLong()))
                .thenAnswer(inv -> pagosPorFactura.getOrDefault(inv.getArgument(0, Long.class), List.of()));
        when(erpCobroClienteRepository.findByFacturaId(anyLong()))
                .thenAnswer(inv -> cobrosPorFactura.getOrDefault(inv.getArgument(0, Long.class), List.of()));
        when(pagoFacturaPorPagarRepository.findByFacturaPorPagarId(anyLong()))
                .thenAnswer(inv -> pagosPorPagar.getOrDefault(inv.getArgument(0, Long.class), List.of()));
        when(erpPagoProveedorRepository.findByFacturaPagarId(anyLong()))
                .thenAnswer(inv -> pagosProveedor.getOrDefault(inv.getArgument(0, Long.class), List.of()));
    }

    private FacturaJpa factura(long id, String tipoDocumento, String estado, LocalDate emision,
                               LocalDate vencimiento, String totalPagar, String saldoPendiente, Long pagoId) {
        FacturaJpa f = new FacturaJpa();
        ReflectionTestUtils.setField(f, "id", id);
        f.setTipoDocumento(tipoDocumento);
        f.setNumeroCompleto("FV-" + id + "-1");
        f.setEstado(estado);
        f.setFechaEmision(emision);
        f.setFechaVencimiento(vencimiento);
        f.setAdquirenteNumDoc("900" + id);
        f.setAdquirenteNombre("Cliente " + id);
        f.setTotalPagar(new BigDecimal(totalPagar));
        if (saldoPendiente != null) f.setSaldoPendiente(new BigDecimal(saldoPendiente));
        f.setPagoId(pagoId);
        return f;
    }

    private FacturaPorPagarJpa facturaPorPagar(long id, String estado, LocalDate emision,
                                               LocalDate vencimiento, String total, String saldoPendiente) {
        FacturaPorPagarJpa f = new FacturaPorPagarJpa();
        ReflectionTestUtils.setField(f, "id", id);
        f.setEmpresaId(EMPRESA);
        f.setNumero("FP-" + id);
        f.setEstado(estado);
        f.setProveedorId("PROV-" + id);
        f.setProveedorNombre("Proveedor " + id);
        f.setFechaEmision(emision);
        f.setFechaVencimiento(vencimiento);
        f.setTotal(new BigDecimal(total));
        // saldo_pendiente es NOT NULL en el esquema AP: siempre viene con valor
        f.setSaldoPendiente(new BigDecimal(saldoPendiente != null ? saldoPendiente : total));
        return f;
    }

    private PagoFacturaJpa pagoFactura(long facturaId, String valor) {
        PagoFacturaJpa p = new PagoFacturaJpa();
        p.setEmpresaId(EMPRESA);
        p.setFacturaId(facturaId);
        p.setPagoId(facturaId * 10);
        p.setFecha(hoy);
        p.setValor(new BigDecimal(valor));
        return p;
    }

    private ErpCobroClienteJpa cobroCliente(long facturaId, String valor) {
        ErpCobroClienteJpa c = new ErpCobroClienteJpa();
        c.setFacturaId(facturaId);
        c.setFecha(hoy);
        c.setValor(new BigDecimal(valor));
        return c;
    }

    private PagoFacturaPorPagarJpa pagoPorPagar(long facturaPorPagarId, String valor) {
        PagoFacturaPorPagarJpa p = new PagoFacturaPorPagarJpa();
        p.setEmpresaId(EMPRESA);
        p.setFacturaPorPagarId(facturaPorPagarId);
        p.setPagoId(facturaPorPagarId * 10);
        p.setFecha(hoy);
        p.setValor(new BigDecimal(valor));
        return p;
    }

    private ErpPagoProveedorJpa pagoProveedor(long facturaPorPagarId, String valor) {
        ErpPagoProveedorJpa p = new ErpPagoProveedorJpa();
        p.setFacturaPagarId(facturaPorPagarId);
        p.setFecha(hoy);
        p.setValor(new BigDecimal(valor));
        return p;
    }

    private static void cuadra(String esperado, BigDecimal obtenido) {
        assertEquals(0, obtenido.compareTo(new BigDecimal(esperado)),
                "esperado " + esperado + " pero fue " + obtenido);
    }

    private static ArApAgingDto.AgingLine lineaPorId(ArApAgingDto dto, boolean esAr, long id) {
        List<ArApAgingDto.AgingLine> lineas = esAr ? dto.ar() : dto.ap();
        return lineas.stream().filter(l -> l.id() == id).findFirst().orElseThrow();
    }

    @Test
    void facturasPorVencerSeAgrupanEnSusBucketsPorEdad() {
        List<FacturaJpa> ar = List.of(
                factura(101L, "01", "EMITIDA", hoy.minusDays(40), hoy.minusDays(10), "100000", null, null),
                factura(102L, "01", "EMITIDA", hoy.minusDays(60), hoy.minusDays(45), "100000", null, null),
                factura(103L, "01", "EMITIDA", hoy.minusDays(90), hoy.minusDays(75), "100000", null, null),
                factura(104L, "01", "EMITIDA", hoy.minusDays(130), hoy.minusDays(120), "100000", null, null),
                factura(105L, "01", "EMITIDA", hoy.minusDays(5), null, "100000", null, null),
                factura(106L, "01", "EMITIDA", hoy.minusDays(2), hoy.plusDays(15), "100000", null, null)
        );
        when(facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(ar);
        when(facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of());

        ArApAgingDto dto = servicio.arApAging(EMPRESA);

        assertEquals(6, dto.ar().size());
        assertEquals("0-30", lineaPorId(dto, true, 101L).bucket());
        assertEquals("31-60", lineaPorId(dto, true, 102L).bucket());
        assertEquals("61-90", lineaPorId(dto, true, 103L).bucket());
        assertEquals("90+", lineaPorId(dto, true, 104L).bucket());
        assertEquals("SIN_VENCIMIENTO", lineaPorId(dto, true, 105L).bucket());
        assertEquals("0-30", lineaPorId(dto, true, 106L).bucket());

        cuadra("200000", dto.totalesAr().d0a30());
        cuadra("100000", dto.totalesAr().d31a60());
        cuadra("100000", dto.totalesAr().d61a90());
        cuadra("100000", dto.totalesAr().d90mas());
        cuadra("100000", dto.totalesAr().sinVencimiento());
        cuadra("600000", dto.totalesAr().total());
    }

    @Test
    void pagosParcialesSeRestanYSeSumanEntreLasDosTablas() {
        when(facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA))
                .thenReturn(List.of(factura(201L, "01", "EMITIDA", hoy.minusDays(30), hoy.minusDays(20),
                        "1000000", null, null)));
        when(facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of());
        pagosPorFactura.put(201L, List.of(pagoFactura(201L, "400000")));
        cobrosPorFactura.put(201L, List.of(cobroCliente(201L, "300000")));

        ArApAgingDto dto = servicio.arApAging(EMPRESA);

        assertEquals(1, dto.ar().size());
        ArApAgingDto.AgingLine linea = lineaPorId(dto, true, 201L);
        cuadra("1000000", linea.total());
        cuadra("700000", linea.pagos());
        cuadra("300000", linea.saldoPendiente());
        assertEquals("0-30", linea.bucket());
        assertFalse(linea.facturaPagada());
        cuadra("300000", dto.totalesAr().total());
    }

    @Test
    void saldoPendienteRegistradoMandaSobreTotalMenosPagos() {
        when(facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA))
                .thenReturn(List.of(factura(301L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(5),
                        "1000000", "50000", null)));
        when(facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of());
        pagosPorFactura.put(301L, List.of(pagoFactura(301L, "900000")));

        ArApAgingDto dto = servicio.arApAging(EMPRESA);

        ArApAgingDto.AgingLine linea = lineaPorId(dto, true, 301L);
        cuadra("900000", linea.pagos());
        cuadra("50000", linea.saldoPendiente());
        cuadra("50000", dto.totalesAr().total());
    }

    @Test
    void estadosExcluidosFacturasPagadasYNotasNoCuentanEnCarteras() {
        FacturaJpa pagada = factura(406L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(5),
                "500000", null, 900L);
        pagada.setFacturaPagada(true);
        List<FacturaJpa> ar = List.of(
                factura(401L, "01", "BORRADOR", hoy.minusDays(10), hoy.minusDays(5), "100000", null, null),
                factura(402L, "01", "RECHAZADO", hoy.minusDays(10), hoy.minusDays(5), "100000", null, null),
                factura(403L, "01", "ANULADA", hoy.minusDays(10), hoy.minusDays(5), "100000", null, null),
                factura(404L, "01", "PAGADA", hoy.minusDays(10), hoy.minusDays(5), "100000", null, null),
                factura(405L, "NA", "EMITIDA", hoy.minusDays(10), hoy.minusDays(5), "100000", null, null),
                pagada,
                factura(407L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(5), "250000", null, null)
        );
        when(facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(ar);

        FacturaPorPagarJpa apPagada = facturaPorPagar(503L, "PENDIENTE", hoy.minusDays(10), hoy.minusDays(5),
                "300000", null);
        apPagada.setFacturaPagada(true);
        when(facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of(
                facturaPorPagar(501L, "CANCELADA", hoy.minusDays(10), hoy.minusDays(5), "100000", null),
                facturaPorPagar(502L, "PAGADA", hoy.minusDays(10), hoy.minusDays(5), "100000", null),
                apPagada,
                facturaPorPagar(504L, "PENDIENTE", hoy.minusDays(10), hoy.minusDays(5), "250000", null)
        ));

        ArApAgingDto dto = servicio.arApAging(EMPRESA);

        assertEquals(1, dto.ar().size());
        assertEquals(407L, dto.ar().get(0).id());
        assertEquals(1, dto.ap().size());
        assertEquals(504L, dto.ap().get(0).id());
        cuadra("250000", dto.totalesAr().total());
        cuadra("250000", dto.totalesAp().total());
    }

    @Test
    void facturasConSaldoCeroNoAparecenEnElAging() {
        when(facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of(
                factura(601L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(5), "500000", null, null),
                factura(602L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(5), "200000", "-100", null),
                factura(603L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(5), "150000", null, null)
        ));
        when(facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of());
        pagosPorFactura.put(601L, List.of(pagoFactura(601L, "300000"), pagoFactura(601L, "200000")));

        ArApAgingDto dto = servicio.arApAging(EMPRESA);

        assertEquals(1, dto.ar().size());
        assertEquals(603L, dto.ar().get(0).id());
        cuadra("150000", dto.totalesAr().total());
    }

    @Test
    void carteraProveedoresReflejaTercerosYTotalesPorBucket() {
        when(facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of());
        when(facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of(
                facturaPorPagar(701L, "PENDIENTE", hoy.minusDays(120), hoy.minusDays(100), "120000", "30000"),
                facturaPorPagar(702L, "PENDIENTE", hoy.minusDays(50), hoy.minusDays(35), "80000", "30000"),
                facturaPorPagar(703L, "PENDIENTE", hoy.minusDays(5), null, "50000", null)
        ));
        pagosPorPagar.put(701L, List.of(pagoPorPagar(701L, "70000")));
        pagosProveedor.put(701L, List.of(pagoProveedor(701L, "20000")));

        ArApAgingDto dto = servicio.arApAging(EMPRESA);

        assertEquals(3, dto.ap().size());
        ArApAgingDto.AgingLine linea701 = lineaPorId(dto, false, 701L);
        assertEquals("PROV-701", linea701.terceroId());
        assertEquals("Proveedor 701", linea701.terceroNombre());
        cuadra("90000", linea701.pagos());
        cuadra("30000", linea701.saldoPendiente());
        assertEquals("90+", linea701.bucket());
        cuadra("30000", lineaPorId(dto, false, 702L).saldoPendiente());
        assertEquals("31-60", lineaPorId(dto, false, 702L).bucket());

        cuadra("30000", dto.totalesAp().d90mas());
        cuadra("30000", dto.totalesAp().d31a60());
        cuadra("50000", dto.totalesAp().sinVencimiento());
        cuadra("110000", dto.totalesAp().total());
        cuadra("0", dto.totalesAr().total());
    }

    @Test
    void totalesCoincidenConLaSumaDeLineasEnAmbasCarteras() {
        when(facturaRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of(
                factura(801L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(10), "400000", null, null),
                factura(802L, "01", "EMITIDA", hoy.minusDays(80), hoy.minusDays(70), "150000", null, null),
                factura(803L, "01", "EMITIDA", hoy.minusDays(10), hoy.minusDays(2), "90000", null, null)
        ));
        when(facturaPorPagarRepository.findByEmpresaIdOrderByCreatedAtDesc(EMPRESA)).thenReturn(List.of(
                facturaPorPagar(811L, "PENDIENTE", hoy.minusDays(30), hoy.minusDays(40), "220000", "150000")
        ));
        pagosPorPagar.put(811L, List.of(pagoPorPagar(811L, "70000")));

        ArApAgingDto dto = servicio.arApAging(EMPRESA);

        cuadra("490000", dto.totalesAr().d0a30());
        cuadra("150000", dto.totalesAr().d61a90());
        cuadra("640000", dto.totalesAr().total());
        cuadra("150000", dto.totalesAp().d31a60());
        cuadra("150000", dto.totalesAp().total());

        BigDecimal sumaAr = dto.ar().stream().map(ArApAgingDto.AgingLine::saldoPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal sumaAp = dto.ap().stream().map(ArApAgingDto.AgingLine::saldoPendiente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        cuadra(sumaAr.toPlainString(), dto.totalesAr().total());
        cuadra(sumaAp.toPlainString(), dto.totalesAp().total());
    }
}