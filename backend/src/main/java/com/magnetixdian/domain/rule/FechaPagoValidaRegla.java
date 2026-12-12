package com.magnetixdian.domain.rule;

import com.magnetixdian.domain.model.ResultadoRegla;
import com.magnetixdian.domain.model.Severidad;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;

/**
 * Regla: FECHA_PAGO_VALIDA — la fecha del pago debe ser razonable.
 * <p>
 * No puede ser futura (respecto a hoy + 1 día de tolerancia).
 * No puede ser anterior al 1 de enero del año gravable.
 * No puede ser posterior al 31 de diciembre del año gravable + 2 meses (prórroga).
 * </p>
 */
@Component
public class FechaPagoValidaRegla implements ReglaValidacion {

    private static final int DIAS_TOLERANCIA_FUTURO = 1;
    private static final int MESES_PRORROGA = 2;

    @Override
    public String codigo() {
        return "FECHA_PAGO_VALIDA";
    }

    @Override
    public String nombre() {
        return "Fecha de pago dentro del rango permitido";
    }

    @Override
    public boolean aplicaA(String formato) {
        return "1001".equals(formato) || "1002".equals(formato);
    }

    @Override
    public List<ResultadoRegla> evaluar(ContextoValidacion contexto) {
        var op = contexto.operacion();
        var fechaPago = op.fechaPago();

        if (fechaPago == null) {
            return List.of();
        }

        List<ResultadoRegla> resultados = new java.util.ArrayList<>();

        // Obtener año gravable del contexto (si no está, usar año actual)
        int anioGravable = contexto.anioGravable() != null ? contexto.anioGravable() : Year.now().getValue();

        LocalDate inicioValido = LocalDate.of(anioGravable, 1, 1);
        LocalDate finValido = LocalDate.of(anioGravable, 12, 31).plusMonths(MESES_PRORROGA);
        LocalDate hoy = LocalDate.now();
        LocalDate maxFuturo = hoy.plusDays(DIAS_TOLERANCIA_FUTURO);

        if (fechaPago.isBefore(inicioValido)) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "Fecha de pago " + fechaPago + " es anterior al inicio del año gravable (" + inicioValido + ").",
                    op.linea(), "fechaPago", "≥ " + inicioValido, fechaPago.toString()));
        }

        if (fechaPago.isAfter(finValido)) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ERROR,
                    "Fecha de pago " + fechaPago + " supera el fin del periodo con prórroga (" + finValido + ").",
                    op.linea(), "fechaPago", "≤ " + finValido, fechaPago.toString()));
        }

        if (fechaPago.isAfter(maxFuturo)) {
            resultados.add(ResultadoRegla.error(
                    codigo(), Severidad.ADVERTENCIA,
                    "Fecha de pago " + fechaPago + " es futura (máximo permitido: " + maxFuturo + ").",
                    op.linea(), "fechaPago", "≤ " + maxFuturo, fechaPago.toString()));
        }

        if (resultados.isEmpty()) {
            resultados.add(ResultadoRegla.ok(codigo()));
        }

        return resultados;
    }
}