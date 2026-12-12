package com.magnetixdian.domain.rule;

import com.magnetixdian.domain.model.ResultadoRegla;
import com.magnetixdian.domain.model.Severidad;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Regla: TIPO_DOCUMENTO_VALIDO — el tipo de documento debe ser válido para el formato.
 * <p>
 * Formato 1001: NIT, CC, CE, PASAPORTE, NITCE, RUT, TI
 * Formato 1002: NIT, CC, CE, PASAPORTE, NITCE, RUT, TI
 * </p>
 */
@Component
public class TipoDocumentoValidoRegla implements ReglaValidacion {

    private static final Set<String> TIPOS_VALIDOS_1001 = Set.of(
            "NIT", "CC", "CE", "PASAPORTE", "NITCE", "RUT", "TI",
            "NIT.", "CC.", "CE.", "PASAPORTE.", "NITCE.", "RUT.", "TI."
    );

    private static final Set<String> TIPOS_VALIDOS_1002 = Set.of(
            "NIT", "CC", "CE", "PASAPORTE", "NITCE", "RUT", "TI"
    );

    @Override
    public String codigo() {
        return "TIPO_DOCUMENTO_VALIDO";
    }

    @Override
    public String nombre() {
        return "Tipo de documento válido para el formato";
    }

    @Override
    public boolean aplicaA(String formato) {
        return "1001".equals(formato) || "1002".equals(formato);
    }

    @Override
    public List<ResultadoRegla> evaluar(ContextoValidacion contexto) {
        var op = contexto.operacion();
        String tipo = op.tipoDocumento();

        if (tipo == null || tipo.isBlank()) {
            return List.of(); // ObligatoriedadCampoRegla maneja campo vacío
        }

        String tipoNormalizado = tipo.trim().toUpperCase();
        Set<String> validos = "1002".equals(contexto.formato())
                ? TIPOS_VALIDOS_1002
                : TIPOS_VALIDOS_1001;

        if (validos.contains(tipoNormalizado)) {
            return List.of(ResultadoRegla.ok(codigo()));
        }

        return List.of(ResultadoRegla.error(
                codigo(), Severidad.ERROR,
                "Tipo de documento '" + tipo + "' no es válido para el formato " + contexto.formato() + ". " +
                        "Valores permitidos: " + String.join(", ", validos),
                op.linea(), "tipoDocumento", "Tipo válido", tipoNormalizado));
    }
}