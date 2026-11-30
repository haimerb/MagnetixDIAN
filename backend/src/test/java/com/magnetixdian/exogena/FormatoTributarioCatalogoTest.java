package com.magnetixdian.exogena;

import com.magnetixdian.domain.exogena.FormatoExogenaRegistry;
import com.magnetixdian.domain.exogena.FormatoTributarioCatalogo;
import com.magnetixdian.interfaces.dto.FormatoTributarioDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormatoTributarioCatalogoTest {

    private final FormatoTributarioCatalogo catalogo = new FormatoTributarioCatalogo();

    @Test
    void catalogoUsaDescripcionesYEstadoDelRegistroOficial() {
        List<FormatoTributarioDto> formatos = catalogo.todos();

        assertEquals(12, formatos.size());
        assertEquals(10, formatos.stream().filter(FormatoTributarioDto::activo).count());
        assertEquals(FormatoTributarioCatalogo.ESTADO_ACTIVO, catalogo.obtener("1001").estado());
        assertEquals(FormatoTributarioCatalogo.ESTADO_ACTIVO, catalogo.obtener("1003").estado());
        assertTrue(catalogo.activo("1003"));
        assertTrue(catalogo.activo("1004"));
        assertTrue(catalogo.activo("1005"));
        assertTrue(catalogo.activo("1006"));
        assertTrue(catalogo.activo("1007"));
        assertTrue(catalogo.activo("1008"));
        assertTrue(formatos.stream().noneMatch(FormatoTributarioDto::prevalidacionOficial));
    }

    @Test
    void formatosOficialesPriorizadosEstanActivosConDescripcionCorrecta() {
        assertEquals("Declaración informativa individual de precios de transferencia",
                catalogo.obtener("1125").descripcion());
        assertEquals("Información de la compra de bonos electrónicos",
                catalogo.obtener("2278").descripcion());
        assertEquals("Información de beneficiarios efectivos",
                catalogo.obtener("5253").descripcion());
        assertEquals("Retenciones en la fuente que le practicaron",
                catalogo.obtener("1003").descripcion());
        assertEquals("Descuentos tributarios solicitados",
                catalogo.obtener("1004").descripcion());
        assertEquals("Impuesto a las Ventas por Pagar (Descontable)",
                catalogo.obtener("1005").descripcion());
        assertEquals("Impuestos a las Ventas por Pagar (Generado)",
                catalogo.obtener("1006").descripcion());
        assertEquals("Ingresos recibidos", catalogo.obtener("1007").descripcion());
        assertEquals("Saldos de Cuentas por Cobrar al 31 de Diciembre",
                catalogo.obtener("1008").descripcion());

        for (String codigo : FormatoExogenaRegistry.FORMATOS_OFICIALES_ACTIVOS) {
            FormatoTributarioDto formato = catalogo.obtener(codigo);
            assertTrue(formato.activo(), codigo);
            assertEquals(FormatoTributarioCatalogo.ESTADO_ACTIVO, formato.estado(), codigo);
            assertEquals("/xsd/dian/2025/" + codigo + ".xsd", formato.xsd(), codigo);
        }
    }

    @Test
    void rutaXsdPorAnioYFormato() {
        assertEquals("/xsd/exogena/2026/1001.xsd", catalogo.rutaXsd(2026, "1001"));
        assertEquals("/xsd/dian/2025/5253.xsd", catalogo.rutaXsd(2026, "5253"));
    }

    @Test
    void formatoNoSoportadoFalla() {
        assertThrows(IllegalArgumentException.class, () -> catalogo.validar("9999"));
    }
}
