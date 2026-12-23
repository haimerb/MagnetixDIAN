package com.magnetixdian.contabilidad;

import com.magnetixdian.application.ServicioPlanCuentas;
import com.magnetixdian.application.ServicioReportesContables;
import com.magnetixdian.infrastructure.persistence.AsientoContableJpa;
import com.magnetixdian.infrastructure.persistence.AsientoContableLineaJpa;
import com.magnetixdian.infrastructure.persistence.AsientoContableRepository;
import com.magnetixdian.infrastructure.persistence.CuentaContableJpa;
import com.magnetixdian.interfaces.dto.CuentaComparativaDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroComparativoDto;
import com.magnetixdian.interfaces.dto.EstadoFinancieroNiifDto;
import com.magnetixdian.interfaces.dto.GrupoEstadoComparativoDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verificación del criterio "Estados financieros cuadran y comparan periodos" (Epic B):
 * la ecuación contable NIIF (activo = pasivo + patrimonio + resultado del ejercicio)
 * se cumple con datos controlados, los asientos no contabilizados se excluyen y
 * el balance comparativo muestra dos periodos con sus totales.
 */
class ServicioReportesContablesNiifTest {

    private static final Long EMPRESA = 1L;
    private static final LocalDate CORTE = LocalDate.of(2026, 3, 31);

    private final AsientoContableRepository asientoRepository = mock(AsientoContableRepository.class);
    private final ServicioPlanCuentas servicioPlanCuentas = mock(ServicioPlanCuentas.class);

    private ServicioReportesContables servicio() {
        return new ServicioReportesContables(asientoRepository, servicioPlanCuentas);
    }

    private CuentaContableJpa cuenta(String codigo, String nombre, String tipo, String naturaleza) {
        CuentaContableJpa c = new CuentaContableJpa();
        c.setEmpresaId(EMPRESA);
        c.setCodigo(codigo);
        c.setNombre(nombre);
        c.setTipo(tipo);
        c.setNaturaleza(naturaleza);
        return c;
    }

    private AsientoContableJpa asiento(String numero, LocalDate fecha, String estado,
                                       CuentaContableJpa cuenta, String debito, String credito) {
        AsientoContableJpa a = new AsientoContableJpa();
        a.setEmpresaId(EMPRESA);
        a.setNumero(numero);
        a.setFecha(fecha);
        a.setEstado(estado);
        a.setDescripcion("Asiento " + numero);
        AsientoContableLineaJpa linea = new AsientoContableLineaJpa();
        linea.setCuentaContable(cuenta);
        linea.setDebito(new BigDecimal(debito));
        linea.setCredito(new BigDecimal(credito));
        a.getLineas().add(linea);
        return a;
    }

    private Map<String, CuentaContableJpa> planCuentas() {
        Map<String, CuentaContableJpa> cuentas = new HashMap<>();
        cuentas.put("1105", cuenta("1105", "Clientes", "ACTIVO", "DEUDORA"));
        cuentas.put("2408", cuenta("2408", "IVA por pagar", "PASIVO", "ACREEDORA"));
        cuentas.put("3105", cuenta("3105", "Capital social", "PATRIMONIO", "ACREEDORA"));
        cuentas.put("4135", cuenta("4135", "Comercio al por mayor", "INGRESO", "ACREEDORA"));
        cuentas.put("5195", cuenta("5195", "Gastos financieros", "EGRESO", "DEUDORA"));
        return cuentas;
    }

    @Test
    void ecuacionContableNiifCuadraConDatosControlados() {
        // Venta: cliente debe 1.190.000, IVA 190.000, ingreso 1.000.000
        AsientoContableJpa venta = asiento("AS-1", LocalDate.of(2026, 3, 10), "CONTABILIZADO",
                planCuentas().get("1105"), "1190000.00", "0.00");
        venta.getLineas().add(linea(planCuentas().get("4135"), "0.00", "1000000.00"));
        venta.getLineas().add(linea(planCuentas().get("2408"), "0.00", "190000.00"));

        // Gasto: 300.000 pagados con cliente
        AsientoContableJpa gasto = asiento("AS-2", LocalDate.of(2026, 3, 15), "CONTABILIZADO",
                planCuentas().get("5195"), "300000.00", "0.00");
        gasto.getLineas().add(linea(planCuentas().get("1105"), "0.00", "300000.00"));

        // Aporte de capital: 400.000
        AsientoContableJpa aporte = asiento("AS-3", LocalDate.of(2026, 3, 5), "CONTABILIZADO",
                planCuentas().get("1105"), "400000.00", "0.00");
        aporte.getLineas().add(linea(planCuentas().get("3105"), "0.00", "400000.00"));

        // Borrador: NO debe contar en el balance
        AsientoContableJpa borrador = asiento("AS-4", LocalDate.of(2026, 3, 20), "BORRADOR",
                planCuentas().get("1105"), "999999.00", "0.00");
        borrador.getLineas().add(linea(planCuentas().get("4135"), "0.00", "999999.00"));

        List<AsientoContableJpa> asientos = List.of(venta, gasto, aporte, borrador);
        when(asientoRepository.findByEmpresaIdOrderByFechaDescIdDesc(EMPRESA)).thenReturn(asientos);
        when(servicioPlanCuentas.asegurar(EMPRESA)).thenReturn(planCuentas());

        EstadoFinancieroNiifDto balance = servicio().balanceGeneralNiif(EMPRESA, CORTE);

        // Activo: 1.190.000 - 300.000 + 400.000 = 1.290.000
        assertEquals(new BigDecimal("1290000.00"), balance.totalActivo());
        // Pasivo: IVA 190.000
        assertEquals(new BigDecimal("190000.00"), balance.totalPasivo());
        // Patrimonio: capital 400.000
        assertEquals(new BigDecimal("400000.00"), balance.totalPatrimonio());
        // Resultado: ingresos 1.000.000 - gastos 300.000 = 700.000
        assertEquals(new BigDecimal("700000.00"), balance.resultadoEjercicio());
        // Ecuación contable: 1.290.000 = 190.000 + 400.000 + 700.000
        assertTrue(balance.ecuacionCuadra());
    }

    @Test
    void ecuacionNoCuadraConDatosDescuadrados() {
        AsientoContableJpa descuadrado = asiento("AS-9", LocalDate.of(2026, 3, 10), "CONTABILIZADO",
                planCuentas().get("1105"), "500000.00", "0.00");
        descuadrado.getLineas().add(linea(planCuentas().get("3105"), "0.00", "100000.00"));

        when(asientoRepository.findByEmpresaIdOrderByFechaDescIdDesc(EMPRESA)).thenReturn(List.of(descuadrado));
        when(servicioPlanCuentas.asegurar(EMPRESA)).thenReturn(planCuentas());

        EstadoFinancieroNiifDto balance = servicio().balanceGeneralNiif(EMPRESA, CORTE);

        assertEquals(new BigDecimal("500000.00"), balance.totalActivo());
        assertEquals(new BigDecimal("100000.00"), balance.totalPatrimonio());
        assertFalse(balance.ecuacionCuadra());
    }

    @Test
    void balanceGeneralComparativoMuestraDosPeriodos() {
        // Periodo comparativo (ene-mar 2026): solo aporte de capital
        AsientoContableJpa aporte = asiento("AS-1", LocalDate.of(2026, 2, 15), "CONTABILIZADO",
                planCuentas().get("1105"), "400000.00", "0.00");
        aporte.getLineas().add(linea(planCuentas().get("3105"), "0.00", "400000.00"));

        // Periodo actual (abr 2026): adicionalmente una venta al crédito
        AsientoContableJpa venta = asiento("AS-2", LocalDate.of(2026, 4, 10), "CONTABILIZADO",
                planCuentas().get("1105"), "200000.00", "0.00");
        venta.getLineas().add(linea(planCuentas().get("4135"), "0.00", "200000.00"));

        when(asientoRepository.findByEmpresaIdOrderByFechaDescIdDesc(EMPRESA))
                .thenReturn(List.of(venta, aporte));
        when(servicioPlanCuentas.asegurar(EMPRESA)).thenReturn(planCuentas());

        EstadoFinancieroComparativoDto comparativo = servicio().balanceGeneralComparativo(
                EMPRESA,
                LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31));

        // Activo al 30-abr: 600.000 (400.000 capital + 200.000 venta)
        assertEquals(0, new BigDecimal("600000.00").compareTo(comparativo.totalActual()));
        // Activo al 31-mar: 400.000
        assertEquals(0, new BigDecimal("400000.00").compareTo(comparativo.totalComparativo()));

        GrupoEstadoComparativoDto activos = comparativo.grupos().stream()
                .filter(g -> "Activos".equals(g.nombre())).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("600000.00").compareTo(activos.totalActual()));
        assertEquals(0, new BigDecimal("400000.00").compareTo(activos.totalComparativo()));

        CuentaComparativaDto clientes = activos.cuentas().stream()
                .filter(c -> "1105".equals(c.codigo())).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("600000.00").compareTo(clientes.saldoActual()));
        assertEquals(0, new BigDecimal("400000.00").compareTo(clientes.saldoComparativo()));
    }

    private AsientoContableLineaJpa linea(CuentaContableJpa cuenta, String debito, String credito) {
        AsientoContableLineaJpa linea = new AsientoContableLineaJpa();
        linea.setCuentaContable(cuenta);
        linea.setDebito(new BigDecimal(debito));
        linea.setCredito(new BigDecimal(credito));
        return linea;
    }
}
