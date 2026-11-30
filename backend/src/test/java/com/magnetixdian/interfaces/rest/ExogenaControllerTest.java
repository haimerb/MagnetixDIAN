package com.magnetixdian.interfaces.rest;

import com.magnetixdian.application.ServicioExogena;
import com.magnetixdian.application.ServicioGeneracionExogena;
import com.magnetixdian.domain.exogena.FormatoExogenaRegistry;
import com.magnetixdian.domain.exogena.FormatoTributarioCatalogo;
import com.magnetixdian.interfaces.dto.ConceptoExogenaDto;
import com.magnetixdian.interfaces.dto.ResultadoGeneracionExogenaDto;
import com.magnetixdian.interfaces.dto.ResultadoValidacionExogenaDto;
import com.magnetixdian.interfaces.dto.SolicitudGeneracionExogenaDto;
import com.magnetixdian.security.AutorizacionEmpresa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ExogenaControllerTest {

    @Mock
    private ServicioGeneracionExogena servicio;
    @Mock
    private ServicioExogena servicioExogena;
    @Mock
    private AutorizacionEmpresa autorizacion;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ExogenaController controller = new ExogenaController(servicio, autorizacion);
        controller.setServicioExogena(servicioExogena);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void listarFormatosOficiales() throws Exception {
        FormatoExogenaRegistry registry = new FormatoExogenaRegistry();
        when(servicio.formatosOficiales()).thenReturn(
                FormatoExogenaRegistry.FORMATOS_OFICIALES_ACTIVOS.stream().map(registry::obtener).toList());

        mockMvc.perform(get("/api/empresas/1/exogena/formatos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("1125"))
                .andExpect(jsonPath("$[0].descripcion")
                        .value("Declaración informativa individual de precios de transferencia"))
                .andExpect(jsonPath("$[0].generadorXml").value("GeneradorXmlExogenaOficial"))
                .andExpect(jsonPath("$[1].codigo").value("2278"))
                .andExpect(jsonPath("$[1].activo").value(true))
                .andExpect(jsonPath("$[2].codigo").value("5253"))
                .andExpect(jsonPath("$[2].activo").value(true))
                .andExpect(jsonPath("$[4].codigo").value("1004"))
                .andExpect(jsonPath("$[4].activo").value(true))
                .andExpect(jsonPath("$[5].codigo").value("1005"))
                .andExpect(jsonPath("$[5].activo").value(true))
                .andExpect(jsonPath("$[6].codigo").value("1006"))
                .andExpect(jsonPath("$[6].activo").value(true))
                .andExpect(jsonPath("$[7].codigo").value("1007"))
                .andExpect(jsonPath("$[7].activo").value(true))
                .andExpect(jsonPath("$[8].codigo").value("1008"))
                .andExpect(jsonPath("$[8].activo").value(true));

        verify(autorizacion).verificar(eq(1L), nullable(Authentication.class));
    }

    @Test
    void listarFormatosTributariosUsaElCatalogoUnificado() throws Exception {
        when(servicioExogena.formatos()).thenReturn(new FormatoTributarioCatalogo().todos());

        mockMvc.perform(get("/api/empresas/1/exogena/formatos-tributarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[2].codigo").value("1005"))
                .andExpect(jsonPath("$[2].descripcion")
                        .value("Impuesto a las Ventas por Pagar (Descontable)"))
                .andExpect(jsonPath("$[2].activo").value(true))
                .andExpect(jsonPath("$[3].codigo").value("1006"))
                .andExpect(jsonPath("$[3].descripcion")
                        .value("Impuestos a las Ventas por Pagar (Generado)"))
                .andExpect(jsonPath("$[3].activo").value(true))
                .andExpect(jsonPath("$[8].codigo").value("1125"))
                .andExpect(jsonPath("$[8].descripcion")
                        .value("Declaración informativa individual de precios de transferencia"))
                .andExpect(jsonPath("$[8].activo").value(true))
                .andExpect(jsonPath("$[9].codigo").value("2278"))
                .andExpect(jsonPath("$[9].descripcion")
                        .value("Información de la compra de bonos electrónicos"))
                .andExpect(jsonPath("$[9].activo").value(true))
                .andExpect(jsonPath("$[10].codigo").value("5253"))
                .andExpect(jsonPath("$[10].descripcion").value("Información de beneficiarios efectivos"))
                .andExpect(jsonPath("$[10].activo").value(true))
                .andExpect(jsonPath("$[11].codigo").value("1004"))
                .andExpect(jsonPath("$[11].activo").value(true));

        verify(servicioExogena).formatos();
    }

    @Test
    void listarConceptosDelFormato() throws Exception {
        when(servicio.conceptos("1125")).thenReturn(List.of(
                new ConceptoExogenaDto("1125", "1001", "Información de terceros", 1001)));

        mockMvc.perform(get("/api/empresas/1/exogena/formatos/1125/conceptos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].formato").value("1125"))
                .andExpect(jsonPath("$[0].codigo").value("1001"));

        verify(servicio).conceptos("1125");
    }

    @Test
    void generarXmlUsaElFormatoDeLaRuta() throws Exception {
        when(servicio.generar(eq(1L), any())).thenReturn(new ResultadoGeneracionExogenaDto(
                "1125", "13", "Formato 1125", 1, "<xml/>", "XSD local", false));

        mockMvc.perform(post("/api/empresas/1/exogena/1125/generar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "formato": "1001",
                                  "anioGravable": 2025,
                                  "filas": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=exogena-1125.xml"))
                .andExpect(jsonPath("$.formato").value("1125"))
                .andExpect(jsonPath("$.prevalidacionOficial").value(false));

        ArgumentCaptor<SolicitudGeneracionExogenaDto> captor =
                ArgumentCaptor.forClass(SolicitudGeneracionExogenaDto.class);
        verify(servicio).generar(eq(1L), captor.capture());
        assertEquals("1125", captor.getValue().formato());
    }

    @Test
    void validarXml() throws Exception {
        when(servicio.validarXml("5253", "<xml/>")).thenReturn(new ResultadoValidacionExogenaDto(
                "5253", false, "XML inválido", false));

        mockMvc.perform(post("/api/empresas/1/exogena/5253/validar-xml")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"xml\":\"<xml/>\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.formato").value("5253"))
                .andExpect(jsonPath("$.valido").value(false));
    }
}
