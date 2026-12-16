package com.magnetixdian.domain.rule;

import com.magnetixdian.domain.model.ResultadoRegla;
import com.magnetixdian.domain.model.Severidad;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Regla: IVA_VALIDACION — validaciones de IVA coherentes con el valor del pago.
 * <p>
 * - IVA pagado no puede superar el valor del pago
 * - IVA descontable no puede superar el IVA pagado
 * - Porcentaje de IVA debe ser válido (0%, 5%, 19%)
 * </p>
 */
@Component
public class IvaValidacionRegla implements ReglaValidacion {

    private static final BigDecimal[] PORCENTAJES_IVA_VALIDOS = {
            BigDecimal.ZERO,
            new BigDecimal("5"),
            new BigDecimal("19")
    };

    @Override
    public String codigo() {
        return "IVA_VALIDACION";
    }

    @Override
    public String nombre() {
        return "Validaciones de IVA coherentes";
    }

    @Override
    public boolean aplicaA(String formato) {
        return "1001".equals(formato) || "1002".equals(formato);
    }

    @Override
    public java.util.List<ResultadoRegla> evaluar(ContextoValidacion contexto) {
        var op = contexto.operacion();
        var resultados = new ArrayList<ResultadoRegla>();

        var valorPago = op.valorPago();
        var ivaPagado = op.ivaPagado();
        var ivaDescontable = op.ivaDescontable();

        if (valorPago == null || valorPago.signum() <= 0) {
            return java.util.List.of(ResultadoRegla.ok(codigo()));
        }

        // IVA pagado no puede superar valor del pago
        if (ivaPagado != null && ivaPagado.signum() > 0) {
            if (ivaPagado.compareTo(valorPago) > 0) {
                resultados.add(ResultadoRegla.error(
                        codigo(), Severidad.ERROR,
                        "El IVA pagado (" + ivaPagado + ") supera el valor del pago (" + valorPago + ").",
                        contexto.operacion().linea(), "ivaPagado", "<= valorPago", ivaPagado.toString()));
            }

            // Validar porcentaje de IVA
            BigDecimal porcentaje = ivaPagado.divide(contexto.operacion().valorPago(), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);

            boolean porcentajeValido = false;
            for (BigDecimal p : new BigDecimal[]{BigDecimal.ZERO, new BigDecimal("5"), new BigDecimal("19")}) {
                if (porcentaje.compareTo(p.setScale(2, RoundingMode.HALF_UP)) == 0) {
                    porcentajeValido = true;
                    break;
                }
            }

            if (!porcentajeValido) {
                resultados.add(ResultadoRegla.error(
                        codigo(), Severidad.ADVERTENCIA,
                        "El porcentaje de IVA calculado (" + porcentaje + "%) no corresponde a una tarifa válida (0%, 5%, 19%).",
                        contexto.operacion().linea(), "ivaPagado", "0%, 5% o 19%", porcentaje.toString()));
            }
        }

        // IVA descontable no puede superar IVA pagado
        if (ivaDescontable != null && ivaDescontable.signum() > 0) {
            if (ivaPagado == null || ivaDescontable.compareTo(ivaPagado) > 0) {
                resultados.add(ResultadoRegla.error(
                        codigo(), Severidad.ERROR,
                        "El IVA descontable (" + ivaDescontable + ") supera el IVA pagado (" + (ivaPagado != null ? ivaPagado : "null") + ").",
                        contexto.operacion().linea(), "ivaDescontable", "<= ivaPagado", ivaDescontable.toString()));
            }
        }

        if (resultados.isEmpty()) {
            resultados.add(ResultadoRegla.ok(codigo()));
        }

        return resultados;
    }
}