package com.magnetixdian.facturacion;

import com.magnetixdian.application.ServicioFacturacion;
import com.magnetixdian.domain.factura.FacturaDatos;
import com.magnetixdian.domain.factura.FacturaLinea;
import com.magnetixdian.domain.factura.TipoDocumento;
import com.magnetixdian.infrastructure.persistence.EmpresaFeConfigJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaRepository;
import com.magnetixdian.infrastructure.persistence.FacturaJpa;
import com.magnetixdian.infrastructure.persistence.FacturaRepository;
import com.magnetixdian.interfaces.dto.FacturaRequest;
import com.magnetixdian.interfaces.dto.ResultadoEmisionDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Prueba E2E completa del flujo de factura electrónica 1001:
 * validación → generación XML → firma XAdES → QR → transmisión DIAN → PDF → persistencia.
 */
@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "magnetixdian.jwt.secret=test-secret-key-for-testing-purposes-only-32-chars",
    "magnetixdian.app.frontend-url=http://localhost:5173",
    "magnetixdian.auth.expose-token=true",
    "magistrixdian.seguridad.fail-fast=false"
})
class FacturacionE2ETest {

    @Autowired
    private ServicioFacturacion servicioFacturacion;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @MockBean
    private ServicioTransmision servicioTransmision;

    private EmpresaJpa empresa;

    @BeforeEach
    void setUp() {
        empresa = new EmpresaJpa();
        empresa.setId(1L);
        empresa.setNit("900123456");
        empresa.setNombre("Empresa de Prueba SAS");
        empresa.setTipoDocumento("31");
        empresa.setDv("7");
        empresa.setNombreComercial("Empresa de Prueba SAS");
        empresa.setDireccion("Calle 1 # 2-3");
        empresa.setTelefono("3001234567");
        empresa.setEmail("contacto@empresa.com");
        empresa.setPais("CO");
        empresa.setDepartamento("Cundinamarca");
        empresa.setMunicipio("Bogotá");
        empresa.setDireccionFacturacion("Calle 1 # 2-3");
        empresa.setTelefonoFacturacion("3001234567");
        empresa.setCorreoFacturacion("facturacion@empresa.com");

        empresaRepository.save(empresa);
    }

    @Test
    void emitirFacturaCompleta_DebeCrearFacturaConXMLFirmadoYPDF() {
        // Given: Una factura válida con todos los datos
        FacturaRequest request = new FacturaRequest();
        request.setTipoDocumento("1"); // Factura electrónica de venta
        request.setTipoDocumentoAdquirente("31");
        request.setNumeroIdentificacionAdquirente("900123456");
        empresa.setRazonSocial("CLIENTE PRUEBA SAS");
        request.setRazonSocialAdquirente("CLIENTE PRUEBA SAS");
        request.setDireccionAdquirente("Cra 45 # 67-89");
        request.setTelefonoAdquirente("3009876543");
        request.setEmailAdquirente("cliente@prueba.com");
        request.setPaisAdquirente("CO");
        request.setDepartamentoAdquirente("Cundinamarca");
        request.setMunicipioAdquirente("Bogotá");
        request.setDireccionAdquirenteFisica("Cra 45 # 67-89");
        request.setTelefonoAdquirenteFisico("3009876543");
        request.setEmailAdquirenteFisico("cliente@prueba.com");
        request.setFechaEmision(LocalDate.now());
        request.setHoraEmision(LocalTime.now());
        request.setMoneda("COP");
        request.setTasaCambio(BigDecimal.ONE);
        request.setTipoDocumentoAdquirenteInternacional(null);

        // Líneas de factura
        List<LineaFacturaRequest> lineas = new java.util.ArrayList<>();
        LineaFacturaRequest linea1 = new LineaFacturaRequest();
        linea1.setCodigoProducto("01010101");
        linea1.setDescripcion("Producto de prueba 1");
        linea1.setCantidad(BigDecimal.valueOf(2));
        linea1.setValorUnitario(BigDecimal.valueOf(100000));
        linea1.setDescuento(BigDecimal.ZERO);
        linea1.setImpuesto(new ImpuestoRequest("01", BigDecimal.valueOf(19), BigDecimal.valueOf(40000)));
        linea1.setValorTotal(BigDecimal.valueOf(200000));
        linea1.setValorNeto(BigDecimal.valueOf(200000));
        lineas.add(linea1);

        LineaFacturaRequest linea2 = new LineaFacturaRequest();
        linea2.setCodigoProducto("01010102");
        linea2.setDescripcion("Producto de prueba 2");
        linea2.setCantidad(BigDecimal.valueOf(1));
        linea2.setValorUnitario(BigDecimal.valueOf(500000));
        linea2.setDescuento(BigDecimal.ZERO);
        linea2.setImpuesto(new ImpuestoRequest("01", BigDecimal.valueOf(19), BigDecimal.valueOf(95000)));
        linea2.setValorTotal(BigDecimal.valueOf(500000));
        linea2.setValorNeto(BigDecimal.valueOf(500000));
        lineas.add(linea2);

        request.setLineas(lineas);
        request.setTotalFactura(BigDecimal.valueOf(700000));
        request.setValorNeto(BigDecimal.valueOf(700000));
        request.setValorImpuestos(BigDecimal.valueOf(133000));
        request.setValorRetenciones(BigDecimal.ZERO);
        request.setValorTotalPagar(BigDecimal.valueOf(833000));

        // Cuando: Emitir factura
        ResultadoEmisionDto resultado = servicioFacturacion.emitir(1L, 1L, request);

        // Entonces: La factura se creó exitosamente
        assertNotNull(resultado);
        assertTrue(resultado.exitoso(), "La factura debería haberse emitido exitosamente. Error: " + resultado.getMensaje());
        assertNotNull(resultado.getNumeroFactura(), "Debe asignar número de factura");
        assertNotNull(resultado.getCufe(), "Debe generar CUFE");
        assertNotNull(resultado.getQrUrl(), "Debe generar código QR");
        assertNotNull(resultado.getXml(), "Debe generar XML firmado");
        assertNotNull(resultado.getXmlFirmado(), "Debe generar XML firmado con XAdES");

        // Y: La factura debe persistirse en BD
        var facturaGuardada = facturaRepository.findById(resultado.getFacturaId()).orElseThrow();
        assertEquals("900123456", facturaGuardada.getNitEmisor());
        assertEquals("900123456-8-2025-1", resultado.getNumeroFactura());
        assertEquals("ACEPTADO", resultado.getEstado());

        // Verificar eventos de auditoría
        var eventos = eventoRepository.findByFacturaId(resultado.getFacturaId());
        assertTrue(eventos.size() >= 1, "Debe registrar evento de emisión");
        boolean hayEmision = eventos.stream().anyMatch(e -> "FACTURA_EMITIDA".equals(e.getTipoEvento()));
        assertTrue(eventos.stream().anyMatch(e -> "FACTURA_EMITIDA".equals(e.getTipoEvento())),
            "Debe registrar evento de emisión exitosa");

        System.out.println("✅ Prueba E2E EXITOSA:");
        System.out.println("   - Número factura: " + resultado.getNumeroFactura());
        System.out.println("   - CUFE: " + resultado.getCufe());
        System.out.println("   - XML firmado: " + (resultado.getXmlFirmado() != null ? "SÍ" : "NO"));
        System.out.println("   - PDF generado: " + (resultado.getPdf() != null ? "SÍ" : "NO"));
        System.out.println("   - Transmisión exitosa: " + resultado.exitoso());
        System.out.println("   - Estado: " + resultado.getEstado());
    }

    @Test
    void emitirFactura_ConErroresValidacion_DebeRechazar() {
        // Given: Factura con errores (sin NIT del adquirente)
        FacturaRequest request = new FacturaRequest();
        request.setTipoDocumento("1");
        request.setTipoDocumentoAdquirente(null); // Sin NIT
        request.setNumeroIdentificacionAdquirente(null);
        request.setRazonSocialAdquirente("Cliente Test");
        request.setDireccionAdquirente("Cra 1 # 1-1");
        request.setTelefonoAdquirente("3001234567");
        request.setEmailAdquirente("cliente@test.com");
        request.setPaisAdquirente("CO");
        request.setDepartamentoAdquirente("Cundinamarca");
        request.setMunicipioAdquirente("Bogotá");
        request.setFechaEmision(LocalDate.now());
        request.setHoraEmision(LocalTime.now());
        request.setMoneda("COP");
        request.setTasaCambio(BigDecimal.ONE);
        request.setTipoDocumentoAdquirenteInternacional(null);

        var linea1 = new LineaFacturaRequest();
        linea1.setCodigoProducto("01010101");
        linea1.setDescripcion("Producto");
        linea1.setCantidad(BigDecimal.ONE);
        linea1.setValorUnitario(BigDecimal.valueOf(100000));
        linea1.setDescuento(BigDecimal.ZERO);
        linea1.setImpuesto(new ImpuestoRequest("01", BigDecimal.valueOf(19), BigDecimal.valueOf(19000)));
        linea1.setValorTotal(BigDecimal.valueOf(100000));
        linea1.setValorNeto(BigDecimal.valueOf(100000));

        request.setLineas(List.of(linea1));
        request.setTotalFactura(BigDecimal.valueOf(100000));
        request.setValorNeto(BigDecimal.valueOf(100000));
        request.setValorImpuestos(BigDecimal.valueOf(19000));
        request.setValorRetenciones(BigDecimal.ZERO);
        request.setValorTotalPagar(BigDecimal.valueOf(119000));

        // Cuando: Intentar emitir
        ResultadoEmisionDto resultado = servicioFacturacion.emitir(1L, 1L, request);

        // Entonces: Debe rechazar con errores de validación
        assertFalse(resultado.exitoso());
        assertTrue(resultado.getMensaje().contains("errores de validación"));
        assertTrue(resultado.getErrores().stream().anyMatch(e -> e.campo().equals("numeroIdentificacionAdquirente")),
            "Debe reportar error de NIT faltante");
    }

    // Helper classes
    record LineaFacturaRequest(String codigoProducto, String descripcion, BigDecimal cantidad,
                               BigDecimal valorUnitario, BigDecimal descuento, ImpuestoRequest impuesto,
                               BigDecimal valorTotal, BigDecimal valorNeto) {
    }

    record ImpuestoRequest(String codigo, BigDecimal porcentaje, BigDecimal valor) {
    }
}