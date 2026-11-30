package com.magnetixdian.domain.exogena;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapeadorExogenaOficialTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MapeadorExogenaOficial mapeador = new MapeadorExogenaOficial();

    @Test
    void mapeaAliasesYValoresNormalizados() throws IOException {
        JsonNode datos = fixture("1125");
        DocumentoExogena documento = mapeador.mapear("1125", datos, cabecera("1125", "13"));

        assertEquals("1125", documento.formato());
        assertEquals("13", documento.version());
        assertEquals(1, documento.codCpt());
        assertEquals(1, documento.numEnvio());
        assertEquals("1000000", documento.valorTotal());
        assertEquals(1, documento.cantReg());
        assertEquals("item", documento.elementoDetalle());
        assertEquals("900123456", documento.registros().get(0).atributos().get("nid"));
        assertEquals("PEREZ", documento.registros().get(0).atributos().get("apl1"));
        assertEquals("1000000", documento.registros().get(0).atributos().get("monto"));
        assertEquals("NO", documento.registros().get(0).atributos().get("reest"));
    }

    @Test
    void mapeaFormato1003ConCptPorDefecto() throws IOException {
        JsonNode datos = fixture("1003");
        DocumentoExogena documento = mapeador.mapear("1003", datos, cabecera("1003", "7"));

        assertEquals("1003", documento.formato());
        assertEquals("7", documento.version());
        assertEquals(1, documento.codCpt());
        assertEquals("rets", documento.elementoDetalle());
        assertEquals("3000000", documento.valorTotal());
        assertEquals(2, documento.cantReg());
        assertEquals("1", documento.registros().get(0).atributos().get("cpt"));
        assertEquals("900123456", documento.registros().get(0).atributos().get("nid"));
        assertEquals("8", documento.registros().get(0).atributos().get("dv"));
        assertEquals("CALLE 26 13 45", documento.registros().get(0).atributos().get("dir"));
        assertEquals("11", documento.registros().get(0).atributos().get("dpto"));
        assertEquals("1", documento.registros().get(0).atributos().get("mcpo"));
        assertEquals("1000000", documento.registros().get(0).atributos().get("valor"));
        assertEquals("100000", documento.registros().get(0).atributos().get("ret"));
    }

    @Test
    void mapeaFormato1004ConCptPorDefecto() throws IOException {
        JsonNode datos = fixture("1004");
        DocumentoExogena documento = mapeador.mapear("1004", datos, cabecera("1004", "8"));

        assertEquals("1004", documento.formato());
        assertEquals("8", documento.version());
        assertEquals(1, documento.codCpt());
        assertEquals("descuentos", documento.elementoDetalle());
        assertEquals("3000000", documento.valorTotal());
        assertEquals(2, documento.cantReg());
        assertEquals("1", documento.registros().get(0).atributos().get("cpt"));
        assertEquals("900123456", documento.registros().get(0).atributos().get("nit"));
        assertEquals("PEREZ", documento.registros().get(0).atributos().get("pap"));
        assertEquals("ANA", documento.registros().get(0).atributos().get("pno"));
        assertEquals("CALLE 26 13 45", documento.registros().get(0).atributos().get("dir"));
        assertEquals("11", documento.registros().get(0).atributos().get("dpto"));
        assertEquals("1", documento.registros().get(0).atributos().get("mun"));
        assertEquals("1", documento.registros().get(0).atributos().get("pais"));
        assertEquals("1000000", documento.registros().get(0).atributos().get("vdesc"));
        assertEquals("100000", documento.registros().get(0).atributos().get("vdescsol"));
    }

    @Test
    void mapeaFormato1005ConCptPorDefecto() throws IOException {
        JsonNode datos = fixture("1005");
        DocumentoExogena documento = mapeador.mapear("1005", datos, cabecera("1005", "8"));

        assertEquals("1005", documento.formato());
        assertEquals("8", documento.version());
        assertEquals(1, documento.codCpt());
        assertEquals("impventas", documento.elementoDetalle());
        assertEquals("3000000", documento.valorTotal());
        assertEquals(2, documento.cantReg());
        assertEquals("31", documento.registros().get(0).atributos().get("tdoc"));
        assertEquals("900123456", documento.registros().get(0).atributos().get("nid"));
        assertEquals("8", documento.registros().get(0).atributos().get("dv"));
        assertEquals("PEREZ", documento.registros().get(0).atributos().get("apl1"));
        assertEquals("ANA", documento.registros().get(0).atributos().get("nom1"));
        assertEquals("TERCERO SAS", documento.registros().get(1).atributos().get("raz"));
        assertEquals("1000000", documento.registros().get(0).atributos().get("vimp"));
        assertEquals("10000", documento.registros().get(0).atributos().get("ivade"));
        assertEquals("5000", documento.registros().get(0).atributos().get("ivavcg"));
        assertFalse(documento.registros().get(0).atributos().containsKey("cpt"));
    }

    @Test
    void mapeaFormato1006ConCptPorDefecto() throws IOException {
        JsonNode datos = fixture("1006");
        DocumentoExogena documento = mapeador.mapear("1006", datos, cabecera("1006", "8"));

        assertEquals("1006", documento.formato());
        assertEquals("8", documento.version());
        assertEquals(1, documento.codCpt());
        assertEquals("impoventas", documento.elementoDetalle());
        assertEquals("4000000", documento.valorTotal());
        assertEquals(2, documento.cantReg());
        assertEquals("31", documento.registros().get(0).atributos().get("tdoc"));
        assertEquals("900123456", documento.registros().get(0).atributos().get("nid"));
        assertEquals("8", documento.registros().get(0).atributos().get("dv"));
        assertEquals("PEREZ", documento.registros().get(0).atributos().get("apl1"));
        assertEquals("ANA", documento.registros().get(0).atributos().get("nom1"));
        assertEquals("TERCERO SAS", documento.registros().get(1).atributos().get("raz"));
        assertEquals("1500000", documento.registros().get(0).atributos().get("imp"));
        assertEquals("15000", documento.registros().get(0).atributos().get("iva"));
        assertEquals("5000", documento.registros().get(0).atributos().get("icon"));
        assertFalse(documento.registros().get(0).atributos().containsKey("cpt"));
    }

    @Test
    void mapeaFormato1007ConIngresosBrutos() throws IOException {
        JsonNode datos = fixture("1007");
        DocumentoExogena documento = mapeador.mapear("1007", datos, cabecera("1007", "9"));

        assertEquals("1007", documento.formato());
        assertEquals("9", documento.version());
        assertEquals(1, documento.codCpt());
        assertEquals("ingresos", documento.elementoDetalle());
        assertEquals("8000000", documento.valorTotal());
        assertEquals(2, documento.cantReg());
        assertEquals("1", documento.registros().get(0).atributos().get("cpt"));
        assertEquals("31", documento.registros().get(0).atributos().get("tdoc"));
        assertEquals("900123456", documento.registros().get(0).atributos().get("nid"));
        assertEquals("PEREZ", documento.registros().get(0).atributos().get("apl1"));
        assertEquals("ANA", documento.registros().get(0).atributos().get("nom1"));
        assertEquals("1", documento.registros().get(0).atributos().get("pais"));
        assertEquals("3000000", documento.registros().get(0).atributos().get("ibru"));
        assertEquals("50000", documento.registros().get(0).atributos().get("dred"));
        assertEquals("TERCERO SAS", documento.registros().get(1).atributos().get("raz"));
    }

    @Test
    void mapeaFormato1008ConSaldosCuentasPorCobrar() throws IOException {
        JsonNode datos = fixture("1008");
        DocumentoExogena documento = mapeador.mapear("1008", datos, cabecera("1008", "7"));

        assertEquals("1008", documento.formato());
        assertEquals("7", documento.version());
        assertEquals(1, documento.codCpt());
        assertEquals("saldoscc", documento.elementoDetalle());
        assertEquals("4000000", documento.valorTotal());
        assertEquals(2, documento.cantReg());
        assertEquals("1", documento.registros().get(0).atributos().get("cpt"));
        assertEquals("31", documento.registros().get(0).atributos().get("tdoc"));
        assertEquals("900123456", documento.registros().get(0).atributos().get("nid"));
        assertEquals("8", documento.registros().get(0).atributos().get("dv"));
        assertEquals("PEREZ", documento.registros().get(0).atributos().get("apl1"));
        assertEquals("ANA", documento.registros().get(0).atributos().get("nom1"));
        assertEquals("CALLE 26 13 45", documento.registros().get(0).atributos().get("dir"));
        assertEquals("11", documento.registros().get(0).atributos().get("dpto"));
        assertEquals("1", documento.registros().get(0).atributos().get("mun"));
        assertEquals("1", documento.registros().get(0).atributos().get("pais"));
        assertEquals("3000000", documento.registros().get(0).atributos().get("sal"));
        assertEquals("TERCERO SAS", documento.registros().get(1).atributos().get("raz"));
        assertEquals("1000000", documento.registros().get(1).atributos().get("sal"));
    }

    @Test
    void rechazaFilaSinCampoObligatorio() {
        ObjectNode fila = objectMapper.createObjectNode();
        fila.put("TIPO_DOCUMENTO", "31");
        ArrayNode filas = objectMapper.createArrayNode();
        filas.add(fila);
        ObjectNode datos = objectMapper.createObjectNode();
        datos.put("anioGravable", 2025);
        datos.set("filas", filas);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mapeador.mapear("1125", datos, cabecera("1125", "13")));

        assertTrue(error.getMessage().contains("nid"));
    }

    @Test
    void rechazaFila1003SinDireccion() {
        ObjectNode fila = objectMapper.createObjectNode();
        fila.put("TIPO_DOCUMENTO", "31");
        fila.put("NIT", "900123456");
        fila.put("DEPARTAMENTO", "11");
        fila.put("MUNICIPIO", "1");
        fila.put("VALOR_PAGO", "1000000");
        fila.put("RETENCION_RENTA", "100000");
        ArrayNode filas = objectMapper.createArrayNode();
        filas.add(fila);
        ObjectNode datos = objectMapper.createObjectNode();
        datos.put("anioGravable", 2025);
        datos.set("filas", filas);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mapeador.mapear("1003", datos, cabecera("1003", "7")));

        assertTrue(error.getMessage().contains("dir"));
    }

    @Test
    void rechazaFila1004SinNit() {
        ObjectNode fila = objectMapper.createObjectNode();
        fila.put("TIPO_DOCUMENTO", "31");
        fila.put("DEPARTAMENTO", "11");
        fila.put("MUNICIPIO", "1");
        fila.put("VALOR_DESCUENTO", "1000000");
        fila.put("VALOR_DESCUENTO_SOLICITADO", "100000");
        ArrayNode filas = objectMapper.createArrayNode();
        filas.add(fila);
        ObjectNode datos = objectMapper.createObjectNode();
        datos.put("anioGravable", 2025);
        datos.set("filas", filas);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mapeador.mapear("1004", datos, cabecera("1004", "8")));

        assertTrue(error.getMessage().contains("nit"));
    }

    @Test
    void rechazaFila1005SinNid() {
        ObjectNode fila = objectMapper.createObjectNode();
        fila.put("TIPO_DOCUMENTO", "31");
        fila.put("IMPUESTO_DESCONTABLE", "1000000");
        fila.put("IVA_DEVOLUCIONES", "10000");
        ArrayNode filas = objectMapper.createArrayNode();
        filas.add(fila);
        ObjectNode datos = objectMapper.createObjectNode();
        datos.put("anioGravable", 2025);
        datos.set("filas", filas);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mapeador.mapear("1005", datos, cabecera("1005", "8")));

        assertTrue(error.getMessage().contains("nid"));
    }

    @Test
    void rechazaFila1006SinNid() {
        ObjectNode fila = objectMapper.createObjectNode();
        fila.put("TIPO_DOCUMENTO", "31");
        fila.put("IMPUESTO_GENERADO", "1000000");
        fila.put("IVA_DEVOLUCIONES", "10000");
        fila.put("IMPUESTO_CONSUMO", "5000");
        ArrayNode filas = objectMapper.createArrayNode();
        filas.add(fila);
        ObjectNode datos = objectMapper.createObjectNode();
        datos.put("anioGravable", 2025);
        datos.set("filas", filas);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mapeador.mapear("1006", datos, cabecera("1006", "8")));

        assertTrue(error.getMessage().contains("nid"));
    }

    @Test
    void rechazaFila1007SinDred() {
        ObjectNode fila = objectMapper.createObjectNode();
        fila.put("TIPO_DOCUMENTO", "31");
        fila.put("IDENTIFICACION", "900123456");
        fila.put("INGRESOS_BRUTOS_RECIBIDOS", "3000000");
        ArrayNode filas = objectMapper.createArrayNode();
        filas.add(fila);
        ObjectNode datos = objectMapper.createObjectNode();
        datos.put("anioGravable", 2025);
        datos.set("filas", filas);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mapeador.mapear("1007", datos, cabecera("1007", "9")));

        assertTrue(error.getMessage().contains("dred"));
    }

    @Test
    void rechazaFila1008SinSaldo() {
        ObjectNode fila = objectMapper.createObjectNode();
        fila.put("TIPO_DOCUMENTO", "31");
        fila.put("IDENTIFICACION", "900123456");
        ArrayNode filas = objectMapper.createArrayNode();
        filas.add(fila);
        ObjectNode datos = objectMapper.createObjectNode();
        datos.put("anioGravable", 2025);
        datos.set("filas", filas);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mapeador.mapear("1008", datos, cabecera("1008", "7")));

        assertTrue(error.getMessage().contains("sal"));
    }

    @Test
    void exponeEncabezadosYConceptosPorFormato() {
        assertTrue(mapeador.encabezados("5253").contains("VTRUPJ"));
        assertTrue(mapeador.encabezados("2278").contains("CLASEBN"));
        assertTrue(mapeador.encabezados("1003").contains("MCPO"));
        assertTrue(mapeador.encabezados("1004").contains("VDESCSOL"));
        assertTrue(mapeador.encabezados("1005").contains("VIMP"));
        assertTrue(mapeador.encabezados("1006").contains("IMP"));
        assertTrue(mapeador.encabezados("1007").contains("IBRU"));
        assertTrue(mapeador.encabezados("1008").contains("SAL"));
        assertFalse(mapeador.encabezados("1125").isEmpty());
        assertEquals(1, mapeador.conceptos("1125").get(0).codCpt());
        assertEquals("BF", mapeador.conceptos("5253").get(0).codigo());
        assertEquals("RET", mapeador.conceptos("1003").get(0).codigo());
        assertEquals("DT", mapeador.conceptos("1004").get(0).codigo());
        assertEquals("IVAD", mapeador.conceptos("1005").get(0).codigo());
        assertEquals("IVAG", mapeador.conceptos("1006").get(0).codigo());
        assertEquals("IR", mapeador.conceptos("1007").get(0).codigo());
        assertEquals("CXC", mapeador.conceptos("1008").get(0).codigo());
    }

    private CabeceraExogena cabecera(String formato, String version) {
        return new CabeceraExogena(formato, version, 2025, 1,
                "2025-01-15T10:00:00Z", "2025-01-01", "2025-12-31", null);
    }

    private JsonNode fixture(String formato) throws IOException {
        try (InputStream entrada = getClass().getResourceAsStream("/exogena/fixtures/" + formato + ".json")) {
            assertNotNull(entrada);
            return objectMapper.readTree(entrada);
        }
    }
}
