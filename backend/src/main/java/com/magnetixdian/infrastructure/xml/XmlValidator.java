package com.magnetixdian.infrastructure.xml;

import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Validador XML contra esquemas XSD oficiales de la DIAN.
 */
@Component
public class XmlValidator {

    private Schema schema1001;
    private Schema schema1002;

    public XmlValidator() {
        try {
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            schema1001 = factory.newSchema(new StreamSource(
                    getClass().getResourceAsStream("/xsd/medio-magnetico-1001.xsd")));
            schema1002 = factory.newSchema(new StreamSource(
                    getClass().getResourceAsStream("/xsd/medio-magnetico-1002.xsd")));
        } catch (SAXException e) {
            throw new IllegalStateException("No se pudieron cargar los esquemas XSD", e);
        }
    }

    public ValidationResult validate(String xml, String formato) {
        Schema schema = switch (formato) {
            case "1001" -> schema1001;
            case "1002" -> schema1002;
            default -> throw new IllegalArgumentException("Formato no soportado: " + formato);
        };

        List<String> errors = new ArrayList<>();
        try (InputStream is = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))) {
            Validator validator = schema.newValidator();
            validator.validate(new StreamSource(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));
            return new ValidationResult(true, List.of());
        } catch (Exception e) {
            String message = e.getMessage();
            if (message != null) {
                // Clean up the error message
                String clean = message.replaceAll("\\s+", " ").trim();
                errors.add(clean);
            } else {
                errors.add("Error de validación XSD: " + e.getClass().getSimpleName());
            }
            return new ValidationResult(false, errors);
        }
    }

    public record ValidationResult(boolean valid, List<String> errors) {
        public static ValidationResult ok() {
            return new ValidationResult(true, List.of());
        }
    }
}