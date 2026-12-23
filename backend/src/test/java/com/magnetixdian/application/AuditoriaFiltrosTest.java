package com.magnetixdian.application;

import com.magnetixdian.infrastructure.persistence.EventoAuditoriaJpa;
import com.magnetixdian.infrastructure.persistence.EventoAuditoriaRepository;
import com.magnetixdian.interfaces.dto.EventoAuditoriaDto;
import com.magnetixdian.interfaces.dto.PaginaDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditoriaFiltrosTest {

    private EventoAuditoriaRepository repository;
    private AuditoriaService servicio;

    @BeforeEach
    void setUp() {
        repository = mock(EventoAuditoriaRepository.class);
        servicio = new AuditoriaService(repository);
    }

    @Test
    void pasaLosFiltrosDeDocumentoAlRepositorio() {
        when(repository.buscar(any(), any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));

        servicio.listar(0, 20, "login", "admin", "FACTURA", "10");

        verify(repository).buscar(eq("login"), eq("admin"), eq("FACTURA"), eq("10"), any(Pageable.class));
    }

    @Test
    void normalizaFiltrosEnBlancoaNulosYRecortaEspacios() {
        when(repository.buscar(any(), any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));

        servicio.listar(0, 20, "  ", "", null, "  10 ");

        verify(repository).buscar(eq(null), eq(null), eq(null), eq("10"), any(Pageable.class));
    }

    @Test
    void limitaPaginaYTamanoDePagina() {
        when(repository.buscar(any(), any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));

        servicio.listar(-5, 500, null, null, null, null);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).buscar(any(), any(), any(), any(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort().toString()).contains("createdAt");
    }

    @Test
    void mapeaEventosADtoConservandoElDocumento() {
        EventoAuditoriaJpa evento = new EventoAuditoriaJpa(7L, "admin", "FACTURA_ENTREGADA_WHATSAPP",
                "factura", "10", "detalle", "10.0.0.1");
        when(repository.buscar(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(evento)));

        PaginaDto<EventoAuditoriaDto> pagina = servicio.listar(0, 20, "factura", null, "factura", "10");

        assertThat(pagina.contenido()).hasSize(1);
        EventoAuditoriaDto dto = pagina.contenido().get(0);
        assertThat(dto.usuario()).isEqualTo("admin");
        assertThat(dto.accion()).isEqualTo("FACTURA_ENTREGADA_WHATSAPP");
        assertThat(dto.entidad()).isEqualTo("factura");
        assertThat(dto.entidadId()).isEqualTo("10");
        assertThat(dto.detalle()).isEqualTo("detalle");
        assertThat(dto.ip()).isEqualTo("10.0.0.1");
    }
}