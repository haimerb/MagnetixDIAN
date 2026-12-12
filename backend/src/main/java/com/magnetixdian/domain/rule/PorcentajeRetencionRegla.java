package com.magnetixdian.domain.rule;

import com.magnetixdian.domain.model.ResultadoRegla;
import com.magnetixdian.domain.model.Severidad;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Regla: PORCENTAJE_RETENCION_VALIDO — las retenciones deben tener porcentajes válidos
 * según el concepto DIAN y la normativa vigente.
 * <p>
 * Valida que:
 * - Retención en la fuente renta: 0%, 1%, 1.5%, 2%, 2.5%, 3%, 3.5%, 4%, 7%, 10%, 15%, 20%, 33%, 35%
 * - Retención IVA: 0%, 15%
 * - Retención ICA: 0% - 1.4% (varía por municipio)
 * - Retención Timbre: 0%, 1%
 * </p>
 */
@Component
public class PorcentajeRetencionRegla implements ReglaValidacion {

    // Porcentajes válidos de retención en la fuente renta (DIAN)
    private static final BigDecimal[] PORCENTAJES_RENTA_VALIDOS = {
            BigDecimal.ZERO,
            new BigDecimal("1"), new BigDecimal("1.5"), new BigDecimal("2"),
            new BigDecimal("2.5"), new BigDecimal("3"), new BigDecimal("3.5"),
            new BigDecimal("4"), new BigDecimal("7"), new BigDecimal("10"),
            new BigDecimal("15"), new BigDecimal("20"), new BigDecimal("33"), new BigDecimal("35")
    };

    private static final BigDecimal[] PORCENTAJES_IVA_VALIDOS = {
            BigDecimal.ZERO, new BigDecimal("15")
    };

    private static final BigDecimal[] PORCENTAJES_TIMBRE_VALIDOS = {
            BigDecimal.ZERO, new BigDecimal("1")
    };

    private static final BigDecimal MAX_ICA = new BigDecimal("1.4");

    private static final Map<String, BigDecimal[]> PORCENTAJES_POR_CAMPO = Map.of(
            "retencionRenta", PORCENTAJES_RENTA_VALIDOS,
            "retencionIva", PORCENTAJES_IVA_VALIDOS,
            "retencionTimbre", PORCENTAJES_TIMBRE_VALIDOS
    );

    @Override
    public String codigo() {
        return "PORCENTAJE_RETENCION_VALIDO";
    }

    @Override
    public String nombre() {
        return "Porcentajes de retención válidos según normativa DIAN";
    }

    @Override
    public boolean aplicaA(String formato) {
        return "1001".equals(formato) || "1002".equals(formato);
    }

    @Override
    public List<ResultadoRegla> evaluar(ContextoValidacion contexto) {
        var op = contexto.operacion();
        var valorPago = op.valorPago();

        if (valorPago == null || valorPago.signum() <= 0) {
            return List.of();
        }

        List<ResultadoRegla> resultados = new ArrayList<>();

        validarPorcentaje(resultados, "retencionRenta", op.retencionRenta(), valorPago, PORCENTAJES_RENTA_VALIDOS, op.linea());
        validarPorcentaje(resultados, "retencionIva", op.retencionIva(), valorPago, PORCENTAJES_IVA_VALIDOS, op.linea());
        validarPorcentaje(resultados, "retencionTimbre", op.retencionTimbre(), valorPago, PORCENTAJES_TIMBRE_VALIDOS, op.linea());
        validarIca(resultados, op.retencionIca(), valorPago, op.linea());

        if (resultados.isEmpty()) {
            resultados.add(ResultadoRegla.ok(codigo()));
        }

        return resultados;
    }

    private void validarPorcentaje(List<ResultadoRegla> resultados, String campo,
                                   BigDecimal retencion, BigDecimal valorPago,
                                   BigDecimal[] porcentajesValidos, Integer linea) {
        if (retencion == null || retencion.signum() == 0) {
            return; // Sin retención = 0% = válido
        }

        if (retencion.signum() < 0) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "La " + campo + " no puede ser negativa.",
                    linea, campo, "≥ 0", retencion.toString()));
            return;
        }

        BigDecimal porcentaje = retencion.divide(valorPago, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        boolean valido = false;
        for (BigDecimal p : porcentajesValidos) {
            if (porcentaje.compareTo(p.setScale(2, RoundingMode.HALF_UP)) == 0) {
                valido = true;
                break;
            }
        }

        if (!valido) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "El porcentaje de " + campo + " (" + porcentaje + "%) no es válido. " +
                            "Valores permitidos: " + formatearPorcentajes(porcentajesValidos),
                    linea, campo, "Porcentaje válido DIAN", porcentaje.toString()));
        }
    }

    private void validarIca(List<ResultadoRegla> resultados, BigDecimal retencion, BigDecimal valorPago, Integer linea) {
        if (retencion == null || retencion.signum() == 0) {
            return;
        }

        if (retencion.signum() < 0) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "La retención ICA no puede ser negativa.",
                    linea, "retencionIca", "≥ 0", retencion.toString()));
            return;
        }

        BigDecimal porcentaje = retencion.divide(valorPago, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        if (porcentaje.compareTo(MAX_ICA) > 0) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "El porcentaje de retención ICA (" + porcentaje + "%) supera el máximo permitido (" + MAX_ICA + "%).",
                    linea, "retencionIca", "≤ " + MAX_ICA + "%", porcentaje.toString()));
        }
    }

    private String formatearPorcentajes(BigDecimal[] porcentajes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < porcentajes.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(porcentajes[i].stripTrailingZeros().toPlainString()).append("%");
        }
        return sb.toString();
    }
}