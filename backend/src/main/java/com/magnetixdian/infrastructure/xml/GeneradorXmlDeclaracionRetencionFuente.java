package com.magnetixdian.infrastructure.xml;

import com.magnetixdian.domain.rule.NitDigitoVerificacionRegla;
import com.magnetixdian.infrastructure.persistence.DeclaracionImpuestoJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaRepository;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

/**
 * Genera el XML de la declaración de Retención en la Fuente (código impuesto '05')
 * conforme al esquema DIAN, listo para presentación en el aplicativo MUISCA.
 */
@Component
public class GeneradorXmlDeclaracionRetencionFuente implements GeneradorXmlDeclaracion {

    private static final String NS = "urn:oecd:ties:ds:dian:declaracion:retencionfuente";
    private static final String FORMATO = "1005";
    private static final String VERSION = "1.0";

    private final EmpresaRepository empresaRepository;

    public GeneradorXmlDeclaracionRetencionFuente(EmpresaRepository empresaRepository) {
        this.empresaRepository = empresaRepository;
    }

    /**
     * Genera el documento XML para la declaración de Retención en la Fuente.
     */
    public String generar(DeclaracionImpuestoJpa declaracion) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            Document doc = factory.newDocumentBuilder().newDocument();

            Element raiz = doc.createElementNS(NS, "dec:DeclaracionRetencionFuente");
            raiz.setAttributeNS("http://www.w3.org/2000/xmlns/", "xmlns:xsi",
                    "http://www.w3.org/2001/XMLSchema-instance");
            raiz.setAttributeNS("http://www.w3.org/2000/xmlns/", "xmlns:dec", NS);
            raiz.setAttribute("anioGravable", String.valueOf(declaracion.getAnioGravable()));
            raiz.setAttribute("formato", FORMATO);
            raiz.setAttribute("version", VERSION);
            doc.appendChild(raiz);

            raiz.appendChild(encabezado(doc, declaracion));
            raiz.appendChild(detalle(doc, declaracion));

            return serializar(doc);
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("No se pudo inicializar el generador XML", e);
        }
    }

    private Element encabezado(Document doc, DeclaracionImpuestoJpa declaracion) {
        EmpresaJpa empresa = empresaRepository.findById(declaracion.getEmpresaId())
                .orElseThrow(() -> new IllegalStateException("Empresa no encontrada: " + declaracion.getEmpresaId()));

        Element encabezado = doc.createElementNS(NS, "dec:Encabezado");

        add(doc, encabezado, "RazonSocial", empresa.getRazonSocial());
        add(doc, encabezado, "TipoDocumento", empresa.getTipoDocumento());
        add(doc, encabezado, "NumeroIdentificacion", empresa.getNit());

        Integer dv = NitDigitoVerificacionRegla.calcularDv(empresa.getNit());
        if (dv != null) {
            add(doc, encabezado, "DigitoVerificacion", String.valueOf(dv));
        }

        add(doc, encabezado, "AnioGravable", String.valueOf(declaracion.getAnioGravable()));
        add(doc, encabezado, "Periodo", declaracion.getPeriodo());
        add(doc, encabezado, "FechaDesde", formatearFecha(declaracion.getFechaDesde()));
        add(doc, encabezado, "FechaHasta", formatearFecha(declaracion.getFechaHasta()));

        if (declaracion.getFechaLimite() != null) {
            add(doc, encabezado, "FechaLimite", formatearFecha(declaracion.getFechaLimite()));
        }

        return encabezado;
    }

    private Element detalle(Document doc, DeclaracionImpuestoJpa declaracion) {
        Element detalle = doc.createElementNS(NS, "dec:Detalle");

        addValor(doc, detalle, "TotalCausado", declaracion.getTotalCausado());
        addValor(doc, detalle, "TotalPagado", declaracion.getTotalPagado());
        addValor(doc, detalle, "Saldo", declaracion.getSaldo());
        add(doc, detalle, "Estado", declaracion.getEstado());

        return detalle;
    }

    private void addValor(Document doc, Element parent, String tag, BigDecimal valor) {
        if (valor != null) {
            add(doc, parent, tag, valor.toPlainString());
        }
    }

    private void add(Document doc, Element parent, String tag, String valor) {
        if (valor == null || valor.isBlank()) {
            return;
        }
        Element el = doc.createElementNS(NS, "dec:" + tag);
        el.setTextContent(valor);
        parent.appendChild(el);
    }

    private String formatearFecha(java.time.LocalDate fecha) {
        return fecha.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private String serializar(Document doc) {
        try {
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(writer));
            return writer.toString();
        } catch (TransformerException e) {
            throw new IllegalStateException("No se pudo serializar el XML", e);
        }
    }
}