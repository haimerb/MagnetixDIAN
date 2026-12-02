package com.magnetixdian.domain.contabilidad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MapeoCuentasActivoTest {

    @Test
    void mapeaSoftwareYLicenciasA170505() {
        assertEquals(PlanCuentas.SOFTWARE, MapeoCuentasActivo.cuenta("Software"));
        assertEquals(PlanCuentas.SOFTWARE, MapeoCuentasActivo.cuenta("Licencia anual"));
        assertEquals(PlanCuentas.SOFTWARE, MapeoCuentasActivo.cuenta("Aplicación web"));
        assertEquals(PlanCuentas.SOFTWARE, MapeoCuentasActivo.cuenta("Activo intangible"));
    }

    @Test
    void usaEquipoDeOficinaComoCuentaPorDefecto() {
        assertEquals(PlanCuentas.EQUIPO_OFICINA, MapeoCuentasActivo.cuenta("Equipo de oficina"));
        assertEquals(PlanCuentas.EQUIPO_OFICINA, MapeoCuentasActivo.cuenta("Maquinaria"));
        assertEquals(PlanCuentas.EQUIPO_OFICINA, MapeoCuentasActivo.cuenta(null));
        assertEquals(PlanCuentas.EQUIPO_OFICINA, MapeoCuentasActivo.cuenta("  "));
    }
}
