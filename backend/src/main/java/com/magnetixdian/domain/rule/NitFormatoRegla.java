package com.magnetixdian.domain.rule;

import com.magnetixdian.domain.model.ResultadoRegla;
import com.magnetixdian.domain.model.Severidad;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Regla: NIT_FORMATO_VALIDO — el NIT debe tener formato numérico sin puntos ni guiones.
 * <p>
 * Formato 1001: El NIT debe contener solo dígitos (sin puntos, guiones ni espacios).
 * El DV se valida por separado en NitDigitoVerificacionRegla.
 * </p>
 */
@Component
public class NitFormatoRegla implements ReglaValidacion {

    private static final Pattern SOLO_DIGITOS = Pattern.compile("^\\d+$");

    @Override
    public String codigo() {
        return "NIT_FORMATO_VALIDO";
    }

    @Override
    public String nombre() {
        return "Formato de NIT válido (solo dígitos)";
    }

    @Override
    public boolean aplicaA(String formato) {
        return "1001".equals(formato) || "1002".equals(formato);
    }

    @Override
    public java.util.List<ResultadoRegla> evaluar(ContextoValidacion contexto) {
        var op = contexto.operacion();
        String nit = op.numeroIdentificacion();
        String tipo = op.tipoDocumento();

        if (nit == null || nit.isBlank()) {
            return java.util.List.of(); // ObligatoriedadCampoRegla maneja campo vacío
        }

        // Solo validar formato para NIT y NITCE
        if (!"NIT".equalsIgnoreCase(contexto.operacion().tipoDocumento())
                && !"NITCE".equalsIgnoreCase(contexto.operacion().tipoDocumento())) {
            return java.util.List.of(ResultadoRegla.ok(codigo()));
        }

        String nitLimpio = nit.replaceAll("[\\s.-]", "");

        if (!SOLO_DIGITOS.matcher(nitLimpio).matches()) {
            return java.util.List.of(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "El NIT '" + nit + "' debe contener solo dígitos (sin puntos, guiones ni espacios).",
                    contexto.operacion().linea(), "numeroIdentificacion", "Solo dígitos", nit));
        }

        // Longitud típica NIT Colombia: 9-10 dígitos
        if (nitLimpio.length() < 8 || nitLimpio.length() > 11) {
            return java.util.List.of(ResultadoRegla.error(
                    codigo(), Severidad.ADVERTENCIA,
                    "El NIT '" + nit + "' tiene longitud inusual (" + nitLimpio.length() + " dígitos). " +
                            "Se esperan 9-10 dígitos para NIT colombiano.",
                    contexto.operacion().linea(), "numeroIdentificacion", "9-10 dígitos", String.valueOf(nitLimpio.length())));
        }

        return java.util.List.of(ResultadoRegla.ok(codigo()));
    }
}