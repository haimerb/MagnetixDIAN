package com.magnetixdian.application.erp;

import com.magnetixdian.domain.erp.evento.ActivoAdquiridoEvent;
import com.magnetixdian.domain.erp.evento.ActivoDadoBajaEvent;
import com.magnetixdian.domain.erp.evento.DepreciacionCalculadaEvent;
import com.magnetixdian.domain.erp.modelo.EstadoErp;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpActivoJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpActivoRepository;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpDepreciacionJpa;
import com.magnetixdian.infrastructure.integracion.erp.persistence.ErpDepreciacionRepository;
import com.magnetixdian.infrastructure.persistence.EmpresaJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaRepository;
import com.magnetixdian.interfaces.dto.erp.ActivoDto;
import com.magnetixdian.interfaces.dto.erp.ActivoRequestDto;
import com.magnetixdian.interfaces.dto.erp.BajaActivoRequestDto;
import com.magnetixdian.interfaces.dto.erp.DepreciacionDto;
import com.magnetixdian.interfaces.dto.erp.DepreciacionRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioActivosTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 3, 15);

    @Mock
    private ErpActivoRepository activos;
    @Mock
    private ErpDepreciacionRepository depreciaciones;
    @Mock
    private PublicadorEventosErp publicador;
    @Mock
    private EmpresaRepository empresas;

    private ServicioActivos servicio;

    @BeforeEach
    void setUp() {
        servicio = new ServicioActivos(activos, depreciaciones, publicador, empresas);
    }

    @Test
    void darAltaInicializaValorLibros() {
        when(activos.save(any(ErpActivoJpa.class))).thenAnswer(invocation -> {
            ErpActivoJpa activo = invocation.getArgument(0);
            ReflectionTestUtils.setField(activo, "id", 1L);
            return activo;
        });

        ActivoDto dto = servicio.darAlta(1L, new ActivoRequestDto("ACT-0001", "Computador",
                "Equipo de oficina", FECHA, new BigDecimal("1000"), new BigDecimal("100"), 12, null));

        assertEquals("ACTIVO", dto.estado());
        assertEquals(new BigDecimal("1000.00"), dto.valorLibros());
        assertEquals(new BigDecimal("0.00"), dto.depreciacionAcumulada());
    }

    @Test
    void darAltaPublicaEventoDeAdquisicion() {
        when(activos.save(any(ErpActivoJpa.class))).thenAnswer(invocation -> {
            ErpActivoJpa activo = invocation.getArgument(0);
            ReflectionTestUtils.setField(activo, "id", 3L);
            return activo;
        });

        servicio.darAlta(1L, new ActivoRequestDto("ACT-0001", "Computador",
                "Equipo de oficina", FECHA, new BigDecimal("1000"), new BigDecimal("100"), 12, null));

        ArgumentCaptor<ActivoAdquiridoEvent> captor = ArgumentCaptor.forClass(ActivoAdquiridoEvent.class);
        verify(publicador).publicar(captor.capture());
        ActivoAdquiridoEvent evento = captor.getValue();
        assertEquals(1L, evento.empresaId());
        assertEquals(3L, evento.activoId());
        assertEquals("ACT-0001", evento.codigo());
        assertEquals("Computador", evento.nombre());
        assertEquals("Equipo de oficina", evento.categoria());
        assertEquals(FECHA, evento.fechaAlta());
        assertEquals(new BigDecimal("1000.00"), evento.valorAdquisicion());
    }

    @Test
    void darAltaRechazaCodigoDuplicado() {
        when(activos.existsByEmpresaIdAndCodigo(1L, "ACT-0001")).thenReturn(true);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> servicio.darAlta(1L, new ActivoRequestDto("ACT-0001", "Computador",
                        "Equipo de oficina", FECHA, new BigDecimal("1000"), new BigDecimal("100"), 12, null)));

        assertEquals("Ya existe un activo con el código ACT-0001 para la empresa", error.getMessage());
        verify(activos, never()).save(any(ErpActivoJpa.class));
    }

    @Test
    void darAltaConvierteConflictoDeUnicidadEnSolicitudInvalida() {
        when(activos.save(any(ErpActivoJpa.class))).thenThrow(new DataIntegrityViolationException(
                "duplicate", new RuntimeException("duplicate key value violates unique constraint \"uq_erp_activo_empresa_codigo\"")));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> servicio.darAlta(1L, new ActivoRequestDto("ACT-0001", "Computador",
                        "Equipo de oficina", FECHA, new BigDecimal("1000"), new BigDecimal("100"), 12, null)));

        assertEquals("Ya existe un activo con el código ACT-0001 para la empresa", error.getMessage());
    }

    @Test
    void darBajaPublicaEventoYRechazaBajaDuplicada() {
        ErpActivoJpa activo = activo();
        ReflectionTestUtils.setField(activo, "id", 5L);
        when(activos.findByIdAndEmpresaId(5L, 1L)).thenReturn(Optional.of(activo));
        when(activos.save(activo)).thenReturn(activo);

        ActivoDto dto = servicio.darBaja(1L, 5L, new BajaActivoRequestDto(FECHA, "Obsolescencia"));

        ArgumentCaptor<ActivoDadoBajaEvent> captor = ArgumentCaptor.forClass(ActivoDadoBajaEvent.class);
        verify(publicador).publicar(captor.capture());
        ActivoDadoBajaEvent evento = captor.getValue();
        assertEquals(1L, evento.empresaId());
        assertEquals(5L, evento.activoId());
        assertEquals("ACT-0001", evento.codigo());
        assertEquals("Equipo de oficina", evento.categoria());
        assertEquals(FECHA, evento.fechaBaja());
        assertEquals(new BigDecimal("1000"), evento.valorAdquisicion());
        assertEquals(new BigDecimal("100"), evento.depreciacionAcumulada());
        assertEquals(new BigDecimal("900"), evento.valorLibros());
        assertEquals("BAJA", dto.estado());

        assertEquals("El activo ya está dado de baja", assertThrows(IllegalArgumentException.class,
                () -> servicio.darBaja(1L, 5L, new BajaActivoRequestDto(FECHA, null))).getMessage());
        verify(publicador).publicar(any());
    }

    @Test
    void calcularDepreciacionPublicaEventoYActualizaActivo() {
        ErpActivoJpa activo = activo();
        when(activos.findByIdAndEmpresaId(1L, 1L)).thenReturn(Optional.of(activo));
        when(depreciaciones.findByActivoIdAndPeriodo(1L, "2026-03")).thenReturn(Optional.empty());
        when(depreciaciones.save(any(ErpDepreciacionJpa.class))).thenAnswer(invocation -> {
            ErpDepreciacionJpa depreciacion = invocation.getArgument(0);
            ReflectionTestUtils.setField(depreciacion, "id", 9L);
            return depreciacion;
        });

        DepreciacionDto dto = servicio.calcularDepreciacion(1L, 1L,
                new DepreciacionRequestDto("2026-03", FECHA));

        assertEquals(new BigDecimal("75.00"), dto.valor());
        assertEquals(new BigDecimal("175.00"), dto.depreciacionAcumulada());
        assertEquals(new BigDecimal("825.00"), dto.valorLibros());
        assertEquals(new BigDecimal("175.00"), activo.getDepreciacionAcumulada());
        assertEquals(new BigDecimal("825.00"), activo.getValorLibros());
        ArgumentCaptor<DepreciacionCalculadaEvent> captor = ArgumentCaptor.forClass(DepreciacionCalculadaEvent.class);
        verify(publicador).publicar(captor.capture());
        assertEquals(9L, captor.getValue().depreciacionId());
        assertEquals("ACT-0001", captor.getValue().codigoActivo());
        assertEquals(new BigDecimal("75.00"), captor.getValue().valor());
        verify(activos).save(activo);
    }

    @Test
    void calcularDepreciacionRechazaPeriodoDuplicado() {
        when(activos.findByIdAndEmpresaId(1L, 1L)).thenReturn(Optional.of(activo()));
        when(depreciaciones.findByActivoIdAndPeriodo(1L, "2026-03")).thenReturn(Optional.of(depreciacion()));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.calcularDepreciacion(1L, 1L, new DepreciacionRequestDto("2026-03", FECHA)));

        verify(depreciaciones, never()).save(any(ErpDepreciacionJpa.class));
        verify(publicador, never()).publicar(any());
    }

    private static ErpActivoJpa activo() {
        ErpActivoJpa activo = new ErpActivoJpa();
        activo.setEmpresaId(1L);
        activo.setCodigo("ACT-0001");
        activo.setNombre("Computador");
        activo.setCategoria("Equipo de oficina");
        activo.setFechaAlta(FECHA);
        activo.setValorAdquisicion(new BigDecimal("1000"));
        activo.setValorResidual(new BigDecimal("100"));
        activo.setVidaUtilMeses(12);
        activo.setDepreciacionAcumulada(new BigDecimal("100"));
        activo.setValorLibros(new BigDecimal("900"));
        activo.setEstado("ACTIVO");
        return activo;
    }

    private static ErpDepreciacionJpa depreciacion() {
        ErpDepreciacionJpa depreciacion = new ErpDepreciacionJpa();
        depreciacion.setEmpresaId(1L);
        depreciacion.setActivoId(1L);
        depreciacion.setPeriodo("2026-03");
        depreciacion.setFecha(FECHA);
        depreciacion.setValor(new BigDecimal("75"));
        depreciacion.setDepreciacionAcumulada(new BigDecimal("175"));
        depreciacion.setValorLibros(new BigDecimal("825"));
        depreciacion.setEstado("REGISTRADO");
        return depreciacion;
    }

    @Test
    void procesarDepreciacionEmpresaCalculaDepreciacionParaActivosActivos() {
        ErpActivoJpa activo = new ErpActivoJpa();
        ReflectionTestUtils.setField(activo, "id", 10L);
        activo.setEmpresaId(1L);
        activo.setCodigo("ACT-0010");
        activo.setNombre("Vehículo");
        activo.setCategoria("Transporte");
        activo.setFechaAlta(LocalDate.of(2025, 1, 15));
        activo.setValorAdquisicion(new BigDecimal("50000"));
        activo.setValorResidual(new BigDecimal("5000"));
        activo.setVidaUtilMeses(60);
        activo.setDepreciacionAcumulada(BigDecimal.ZERO);
        activo.setValorLibros(new BigDecimal("50000"));
        activo.setEstado(EstadoErp.ACTIVO.name());

        when(activos.findByEmpresaIdAndEstado(1L, EstadoErp.ACTIVO.name())).thenReturn(List.of(activo));
        when(depreciaciones.findByActivoIdAndPeriodo(10L, "2026-02")).thenReturn(Optional.empty());
        when(depreciaciones.save(any(ErpDepreciacionJpa.class))).thenAnswer(invocation -> {
            ErpDepreciacionJpa d = invocation.getArgument(0);
            ReflectionTestUtils.setField(d, "id", 20L);
            return d;
        });
        when(activos.save(any(ErpActivoJpa.class))).thenAnswer(invocation -> invocation.getArgument(0));

        servicio.procesarDepreciacionEmpresa(1L, "2026-02", LocalDate.of(2026, 2, 28));

        verify(depreciaciones).save(any(ErpDepreciacionJpa.class));
        verify(publicador).publicar(any(DepreciacionCalculadaEvent.class));
        assertEquals(new BigDecimal("750.00"), activo.getDepreciacionAcumulada());
        assertEquals(new BigDecimal("49250.00"), activo.getValorLibros());
    }

    @Test
    void procesarDepreciacionEmpresaOmiteActivoYaDepreciadoEnPeriodo() {
        ErpActivoJpa activo = new ErpActivoJpa();
        ReflectionTestUtils.setField(activo, "id", 11L);
        activo.setEmpresaId(1L);
        activo.setCodigo("ACT-0011");
        activo.setNombre("Vehículo 2");
        activo.setCategoria("Transporte");
        activo.setFechaAlta(LocalDate.of(2025, 1, 15));
        activo.setValorAdquisicion(new BigDecimal("50000"));
        activo.setValorResidual(new BigDecimal("5000"));
        activo.setVidaUtilMeses(60);
        activo.setDepreciacionAcumulada(BigDecimal.ZERO);
        activo.setValorLibros(new BigDecimal("50000"));
        activo.setEstado(EstadoErp.ACTIVO.name());

        when(activos.findByEmpresaIdAndEstado(1L, EstadoErp.ACTIVO.name())).thenReturn(List.of(activo));
        when(depreciaciones.findByActivoIdAndPeriodo(11L, "2026-02")).thenReturn(Optional.of(depreciacion()));

        servicio.procesarDepreciacionEmpresa(1L, "2026-02", LocalDate.of(2026, 2, 28));

        verify(depreciaciones, never()).save(any(ErpDepreciacionJpa.class));
        verify(publicador, never()).publicar(any(DepreciacionCalculadaEvent.class));
    }

    @Test
    void procesarDepreciacionEmpresaAplicaProRataParaActivoAdquiridoMesActual() {
        ErpActivoJpa activo = new ErpActivoJpa();
        ReflectionTestUtils.setField(activo, "id", 12L);
        activo.setEmpresaId(1L);
        activo.setCodigo("ACT-0012");
        activo.setNombre("Mobiliario");
        activo.setCategoria("Mobiliario");
        activo.setFechaAlta(LocalDate.of(2026, 2, 20));
        activo.setValorAdquisicion(new BigDecimal("10000"));
        activo.setValorResidual(BigDecimal.ZERO);
        activo.setVidaUtilMeses(120);
        activo.setDepreciacionAcumulada(BigDecimal.ZERO);
        activo.setValorLibros(new BigDecimal("10000"));
        activo.setEstado(EstadoErp.ACTIVO.name());

        when(activos.findByEmpresaIdAndEstado(1L, EstadoErp.ACTIVO.name())).thenReturn(List.of(activo));
        when(depreciaciones.findByActivoIdAndPeriodo(12L, "2026-02")).thenReturn(Optional.empty());
        when(depreciaciones.save(any(ErpDepreciacionJpa.class))).thenAnswer(invocation -> {
            ErpDepreciacionJpa d = invocation.getArgument(0);
            ReflectionTestUtils.setField(d, "id", 21L);
            return d;
        });
        when(activos.save(any(ErpActivoJpa.class))).thenAnswer(invocation -> invocation.getArgument(0));

        servicio.procesarDepreciacionEmpresa(1L, "2026-02", LocalDate.of(2026, 2, 28));

        verify(depreciaciones).save(any(ErpDepreciacionJpa.class));
        verify(publicador).publicar(any(DepreciacionCalculadaEvent.class));
        assertEquals(new BigDecimal("26.78"), activo.getDepreciacionAcumulada().setScale(2, RoundingMode.HALF_UP));
        assertEquals(new BigDecimal("9973.22"), activo.getValorLibros().setScale(2, RoundingMode.HALF_UP));
    }

    @Test
    void procesarDepreciacionEmpresaOmiteActivoConFechaAltaPosterior() {
        ErpActivoJpa activo = new ErpActivoJpa();
        ReflectionTestUtils.setField(activo, "id", 13L);
        activo.setEmpresaId(1L);
        activo.setCodigo("ACT-0013");
        activo.setNombre("Equipo futuro");
        activo.setCategoria("Equipo");
        activo.setFechaAlta(LocalDate.of(2026, 3, 1));
        activo.setValorAdquisicion(new BigDecimal("10000"));
        activo.setValorResidual(BigDecimal.ZERO);
        activo.setVidaUtilMeses(120);
        activo.setDepreciacionAcumulada(BigDecimal.ZERO);
        activo.setValorLibros(new BigDecimal("10000"));
        activo.setEstado(EstadoErp.ACTIVO.name());

        when(activos.findByEmpresaIdAndEstado(1L, EstadoErp.ACTIVO.name())).thenReturn(List.of(activo));

        servicio.procesarDepreciacionEmpresa(1L, "2026-02", LocalDate.of(2026, 2, 28));

        verify(depreciaciones, never()).save(any(ErpDepreciacionJpa.class));
        verify(publicador, never()).publicar(any(DepreciacionCalculadaEvent.class));
    }

    @Test
    void procesarDepreciacionEmpresaOmiteActivoTotalmenteDepreciado() {
        ErpActivoJpa activo = new ErpActivoJpa();
        ReflectionTestUtils.setField(activo, "id", 14L);
        activo.setEmpresaId(1L);
        activo.setCodigo("ACT-0014");
        activo.setNombre("Equipo viejo");
        activo.setCategoria("Equipo");
        activo.setFechaAlta(LocalDate.of(2020, 1, 1));
        activo.setValorAdquisicion(new BigDecimal("5000"));
        activo.setValorResidual(new BigDecimal("500"));
        activo.setVidaUtilMeses(60);
        activo.setDepreciacionAcumulada(new BigDecimal("4500"));
        activo.setValorLibros(new BigDecimal("500"));
        activo.setEstado(EstadoErp.ACTIVO.name());

        when(activos.findByEmpresaIdAndEstado(1L, EstadoErp.ACTIVO.name())).thenReturn(List.of(activo));

        servicio.procesarDepreciacionEmpresa(1L, "2026-02", LocalDate.of(2026, 2, 28));

        verify(depreciaciones, never()).save(any(ErpDepreciacionJpa.class));
        verify(publicador, never()).publicar(any(DepreciacionCalculadaEvent.class));
    }
}
