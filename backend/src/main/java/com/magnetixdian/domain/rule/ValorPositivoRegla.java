package com.magnetixdian.domain.rule;

import com.magnetixdian.domain.model.ResultadoRegla;
import com.magnetixdian.domain.model.Severidad;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Regla: VALOR_POSITIVO — los valores monetarios deben ser positivos donde corresponda.
 * <p>
 * - Valor del pago: debe ser > 0 (excepto si es cuantía menor)
 * - Retenciones: no pueden ser negativas
 * - IVA: no puede ser negativo
 * - Valores de gasto/costo: no pueden ser negativos
 * </p>
 */
@Component
public class ValorPositivoRegla implements ReglaValidacion {

    @Override
    public String codigo() {
        return "VALOR_POSITIVO";
    }

    @Override
    public String nombre() {
        return "Valores monetarios positivos";
    }

    @Override
    public boolean aplicaA(String formato) {
        return "1001".equals(formato) || "1002".equals(formato);
    }

    @Override
    public java.util.List<ResultadoRegla> evaluar(ContextoValidacion contexto) {
        var op = contexto.operacion();
        List<ResultadoRegla> resultados = new ArrayList<>();

        // Valor del pago
        if (op.valorPago() != null) {
            if (op.valorPago().signum() <= 0) {
                if (!op.cuantiaMenor()) {
                    resultados.add(ResultadoRegla.error(
                            codigo(), Severidad.ERROR,
                            "El valor del pago debe ser mayor a cero (actual: " + op.valorPago() + ").",
                            op.linea(), "valorPago", "> 0", op.valorPago().toString()));
                }
            }
        }

        // Retenciones no negativas
        validarNoNegativo(resultados, "retencionRenta", op.retencionRenta(), op.linea());
        validarNoNegativo(resultados, "retencionIva", op.retencionIva(), op.linea());
        validarNoNegativo(resultados, "retencionIca", op.retencionIca(), op.linea());
        validarNoNegativo(resultados, "retencionTimbre", op.retencionTimbre(), op.linea());

        // IVA no negativo
        validarNoNegativo(resultados, "ivaPagado", op.ivaPagado(), op.linea());
        validarNoNegativo(resultados, "ivaDescontable", op.ivaDescontable(), op.linea());

        // Gastos y costos no negativos
        validarNoNegativo(resultados, "valorGasto", op.valorGasto(), op.linea());
        validarNoNegativo(resultados, "valorCosto", op.valorCosto(), op.linea());
        validarNoNegativo(resultados, "valorNc", op.valorNc(), op.linea());

        if (resultados.isEmpty()) {
            resultados.add(ResultadoRegla.ok(codigo()));
        }

        return resultados;
    }

    private void validarNoNegativo(List<ResultadoRegla> resultados, String campo,
                                   BigDecimal valor, Integer linea) {
        if (valor != null && valor.signum() < 0) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "El campo '" + campo + "' no puede ser negativo (actual: " + valor + ").",
                    linea, campo, ">= 0", valor.toString()));
        }
    }
}