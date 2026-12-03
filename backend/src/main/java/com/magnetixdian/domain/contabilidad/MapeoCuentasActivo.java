package com.magnetixdian.domain.contabilidad;

import java.util.Locale;

public final class MapeoCuentasActivo {

    private MapeoCuentasActivo() {
    }

    public static String cuenta(String categoria) {
        String normalizada = normalizar(categoria);
        if (normalizada.contains("software")
                || normalizada.contains("licencia")
                || normalizada.contains("intangible")
                || normalizada.contains("aplicacion")
                || normalizada.contains("programa")) {
            return PlanCuentas.SOFTWARE;
        }
        return PlanCuentas.EQUIPO_OFICINA;
    }

    private static String normalizar(String categoria) {
        if (categoria == null) {
            return "";
        }
        return categoria.trim().toLowerCase(Locale.ROOT)
                .replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u")
                .replace("ü", "u");
    }
}
