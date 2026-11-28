package com.magnetixdian.infrastructure.xml;

import com.magnetixdian.infrastructure.persistence.EmpresaJpa;
import com.magnetixdian.infrastructure.persistence.MedioMagneticoJpa;
import com.magnetixdian.infrastructure.persistence.OperacionJpa;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeneradorXmlMedioMagneticoTest {

    private final GeneradorXml1001 generador1001 = new GeneradorXml1001(null);
    private final GeneradorXml1002 generador1002 = new GeneradorXml1002();

    @Test
    void generaXml1001ValidoYCoincideConGolden() throws Exception {
        MedioMagneticoJpa medio = medio("1001");
        List<OperacionJpa> operaciones = List.of(
                operacion("900123456", 1, "2012",
                        bd("3000000.00"), bd("300000.00"), bd("0.00"), bd("0.00"),
                        bd("0.00"), bd("570000.00"), bd("3000000.00"), bd("0.00")),
                operacion("830111122", 5, "2005",
                        bd("12000000.00"), bd("1320000.00"), bd("0.00"), bd("0.00"),
                        bd("0.00"), bd("0.00"), bd("12000000.00"), bd("0.00")),
                operacion("107568942", 0, "2009",
                        bd("5000000.00"), bd("0.00"), bd("0.00"), bd("0.00"),
                        bd("0.00"), bd("0.00"), bd("5000000.00"), bd("0.00")));

        String xml = generador1001.generar(medio, operaciones);

        validarConXsd(xml, "1001");
        assertEquals(normalizar(golden("1001")), normalizar(xml), "1001");
    }

    @Test
    void generaXml1002ValidoYCoincideConGolden() throws Exception {
        MedioMagneticoJpa medio = medio("1002");
        List<OperacionJpa> operaciones = List.of(
                operacion("900123456", 1, "7001",
                        bd("2500000.00"), null, null, null, null, null, null, bd("2500000.00")),
                operacion("830111122", 5, "7002",
                        bd("800000.00"), bd("80000.00"), null, null, null, null, null, null));

        String xml = generador1002.generar(medio, operaciones);

        validarConXsd(xml, "1002");
        assertEquals(normalizar(golden("1002")), normalizar(xml), "1002");
    }

    @Test
    void esquemaRechazaDetalleIncompleto() throws Exception {
        String xml = generador1002.generar(medio("1002"), List.of(
                operacion("900123456", 1, "7001",
                        bd("2500000.00"), null, null, null, null, null, null, bd("2500000.00"))));
        String invalido = xml.replace("<em:ValorMovimiento>2500000.00</em:ValorMovimiento>", "");

        assertThrows(IllegalArgumentException.class, () -> validarConXsd(invalido, "1002"));
    }

    private static MedioMagneticoJpa medio(String formato) {
        return new MedioMagneticoJpa(new EmpresaJpa("900123456", "MAGNETIXDIAN SAS"), formato, 2025);
    }

    private static OperacionJpa operacion(
            String numeroIdentificacion, Integer dv, String concepto,
            BigDecimal valorPago, BigDecimal retencionRenta, BigDecimal retencionIva,
            BigDecimal retencionIca, BigDecimal retencionTimbre, BigDecimal ivaPagado,
            BigDecimal valorGasto, BigDecimal valorNc) {
        OperacionJpa operacion = new OperacionJpa();
        ReflectionTestUtils.setField(operacion, "tipoDocumento", "NIT");
        ReflectionTestUtils.setField(operacion, "numeroIdentificacion", numeroIdentificacion);
        ReflectionTestUtils.setField(operacion, "dv", dv);
        ReflectionTestUtils.setField(operacion, "concepto", concepto);
        ReflectionTestUtils.setField(operacion, "valorPago", valorPago);
        ReflectionTestUtils.setField(operacion, "retencionRenta", retencionRenta);
        ReflectionTestUtils.setField(operacion, "retencionIva", retencionIva);
        ReflectionTestUtils.setField(operacion, "retencionIca", retencionIca);
        ReflectionTestUtils.setField(operacion, "retencionTimbre", retencionTimbre);
        ReflectionTestUtils.setField(operacion, "ivaPagado", ivaPagado);
        ReflectionTestUtils.setField(operacion, "valorGasto", valorGasto);
        ReflectionTestUtils.setField(operacion, "valorNc", valorNc);
        return operacion;
    }

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    private static String golden(String formato) throws Exception {
        Path raiz = Paths.get("").toAbsolutePath();
        Path base = Files.exists(raiz.resolve("docs/ejemplos")) ? raiz : raiz.getParent();
        Path archivo = base.resolve("docs/ejemplos")
                .resolve("medio-magnetico-" + formato + "-golden.xml");
        return Files.readString(archivo, StandardCharsets.UTF_8);
    }

    private static void validarConXsd(String xml, String formato) {
        try (InputStream xsd = GeneradorXmlMedioMagneticoTest.class
                .getResourceAsStream("/xsd/medio-magnetico-" + formato + ".xsd")) {
            assertNotNull(xsd, formato);
            SchemaFactory fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Schema schema = fabrica.newSchema(new StreamSource(xsd));
            var validador = schema.newValidator();
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validador.validate(new StreamSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new IllegalArgumentException("XML " + formato + " inválido: " + e.getMessage(), e);
        }
    }

    private static String normalizar(String xml) throws Exception {
        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        Document documento = fabrica.newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        return canonico(documento.getDocumentElement());
    }

    private static String canonico(Element elemento) {
        StringBuilder salida = new StringBuilder("<").append(elemento.getTagName());
        NamedNodeMap atributos = elemento.getAttributes();
        List<String> nombres = new ArrayList<>();
        for (int i = 0; i < atributos.getLength(); i++) {
            nombres.add(atributos.item(i).getNodeName());
        }
        Collections.sort(nombres);
        for (String nombre : nombres) {
            salida.append(' ').append(nombre).append("=\"")
                    .append(atributos.getNamedItem(nombre).getNodeValue()).append('"');
        }
        salida.append('>');
        NodeList hijos = elemento.getChildNodes();
        for (int i = 0; i < hijos.getLength(); i++) {
            Node hijo = hijos.item(i);
            if (hijo.getNodeType() == Node.ELEMENT_NODE) {
                salida.append(canonico((Element) hijo));
            } else if (hijo.getNodeType() == Node.TEXT_NODE && !hijo.getNodeValue().isBlank()) {
                salida.append(hijo.getNodeValue()
                        .replace("&", "&amp;")
                        .replace("<", "&lt;"));
            }
        }
        return salida.append("</").append(elemento.getTagName()).append('>').toString();
    }
}
