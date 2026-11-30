package com.magnetixdian.domain.exogena;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class MapeadorExogenaOficial {

    public static final String FORMATO_1003 = "1003";
    public static final String FORMATO_1004 = "1004";
    public static final String FORMATO_1005 = "1005";
    public static final String FORMATO_1006 = "1006";
    public static final String FORMATO_1007 = "1007";
    public static final String FORMATO_1008 = "1008";
    public static final String FORMATO_1125 = "1125";
    public static final String FORMATO_2278 = "2278";
    public static final String FORMATO_5253 = "5253";

    private static final Map<String, List<String>> CAMPOS = new LinkedHashMap<>();
    private static final Map<String, Map<String, String>> ALIAS = new LinkedHashMap<>();
    private static final Map<String, List<String>> OBLIGATORIOS = new LinkedHashMap<>();
    private static final Map<String, Map<String, String>> VALORES_POR_DEFECTO = new LinkedHashMap<>();
    private static final Map<String, List<ConceptoExogena>> CONCEPTOS = new LinkedHashMap<>();
    private static final Map<String, String> ELEMENTOS = Map.of(
            FORMATO_1003, "rets",
            FORMATO_1004, "descuentos",
            FORMATO_1005, "impventas",
            FORMATO_1006, "impoventas",
            FORMATO_1007, "ingresos",
            FORMATO_1008, "saldoscc",
            FORMATO_1125, "item",
            FORMATO_2278, "comprabonos",
            FORMATO_5253, "bene");
    private static final Map<String, String> ATRIBUTO_TOTAL = Map.of(
            FORMATO_1003, "valor",
            FORMATO_1004, "vdesc",
            FORMATO_1005, "vimp",
            FORMATO_1006, "imp",
            FORMATO_1007, "ibru",
            FORMATO_1008, "sal",
            FORMATO_1125, "monto",
            FORMATO_2278, "vtotal",
            FORMATO_5253, "vtrupj");
    private static final Map<String, Integer> LIMITE_REGISTROS = Map.of(
            FORMATO_1003, 9999,
            FORMATO_1004, 9999,
            FORMATO_1005, 9999,
            FORMATO_1006, 9999,
            FORMATO_1007, 9999,
            FORMATO_1008, 9999,
            FORMATO_1125, 9999,
            FORMATO_2278, 9999,
            FORMATO_5253, 5000);
    private static final Set<String> ATRIBUTOS_ENTEROS = Set.of(
            "cpt", "tdoc", "tdocb", "dv", "dpto", "mcpo", "tipvinc", "top", "pais", "paina",
            "paire", "natdeope", "globseg", "tiprang", "paranlz", "clasebn", "tinfo",
            "papjpd", "prupjpd");
    private static final Set<String> ATRIBUTOS_DINERO = Set.of(
            "monto", "montoprin", "saldoprin", "ajuste", "vtotal", "valor", "ret",
            "vdesc", "vdescsol", "vtrupjbe", "vtprpj", "vtrupj", "papj", "prupj",
            "vimp", "ivade", "ivavcg", "imp", "iva", "icon", "ibru", "dred", "sal");
    private static final Set<String> ATRIBUTOS_IDENTIFICACION = Set.of("nid", "nitb", "nit");
    private static final Set<String> ATRIBUTOS_SI_NO = Set.of("reest", "accost", "cosdedren");
    private static final Set<String> ATRIBUTOS_FECHA = Set.of("fena", "fein", "fefi");

    static {
        CAMPOS.put(FORMATO_1003, List.of(
                "cpt", "tdoc", "nid", "dv", "apl1", "apl2", "nom1", "nom2", "raz",
                "dir", "dpto", "mcpo", "valor", "ret"));
        CAMPOS.put(FORMATO_1004, List.of(
                "cpt", "tdoc", "nit", "pap", "sap", "pno", "ono", "raz",
                "dir", "dpto", "mun", "pais", "email", "vdesc", "vdescsol"));
        CAMPOS.put(FORMATO_1005, List.of(
                "tdoc", "nid", "dv", "apl1", "apl2", "nom1", "nom2", "raz",
                "vimp", "ivade", "ivavcg"));
        CAMPOS.put(FORMATO_1006, List.of(
                "tdoc", "nid", "dv", "apl1", "apl2", "nom1", "nom2", "raz",
                "imp", "iva", "icon"));
        CAMPOS.put(FORMATO_1007, List.of(
                "cpt", "tdoc", "nid", "apl1", "apl2", "nom1", "nom2", "raz",
                "pais", "ibru", "dred"));
        CAMPOS.put(FORMATO_1008, List.of(
                "cpt", "tdoc", "nid", "dv", "apl1", "apl2", "nom1", "nom2", "raz",
                "dir", "dpto", "mun", "pais", "sal"));
        CAMPOS.put(FORMATO_1125, List.of(
                "tdoc", "nid", "apl1", "apl2", "nom1", "nom2", "raz", "tipvinc", "top", "pais",
                "ciudad", "natdeope", "monto", "cosdedren", "montoprin", "saldoprin", "met",
                "indrent", "spos", "sneg", "apos", "aneg", "vaco", "globseg", "tipajus", "tiprang",
                "liminp", "med", "limsup", "liminn", "medn", "limsun", "paranlz", "ajuste",
                "reest", "accost"));
        CAMPOS.put(FORMATO_2278, List.of(
                "tdocb", "nitb", "pap", "sap", "pno", "ono", "raz", "dir", "dpto", "mun",
                "pais", "email", "clasebn", "vtotal"));
        CAMPOS.put(FORMATO_5253, List.of(
                "tinfo", "tdoc", "nid", "apl1", "apl2", "nom1", "nom2", "fena", "paina", "dir",
                "dpto", "mun", "paire", "email", "fein", "fefi", "papj", "papjpd", "prupj",
                "prupjpd", "vtrupjbe", "vtprpj", "vtrupj", "ifide"));

        OBLIGATORIOS.put(FORMATO_1003, List.of(
                "cpt", "tdoc", "nid", "dir", "dpto", "mcpo", "valor", "ret"));
        OBLIGATORIOS.put(FORMATO_1004, List.of(
                "cpt", "tdoc", "nit", "pais", "vdesc", "vdescsol"));
        OBLIGATORIOS.put(FORMATO_1005, List.of("tdoc", "nid", "vimp", "ivade"));
        OBLIGATORIOS.put(FORMATO_1006, List.of("tdoc", "nid", "imp", "iva", "icon"));
        OBLIGATORIOS.put(FORMATO_1007, List.of("cpt", "tdoc", "nid", "pais", "ibru", "dred"));
        OBLIGATORIOS.put(FORMATO_1008, List.of("cpt", "tdoc", "nid", "pais", "sal"));
        OBLIGATORIOS.put(FORMATO_1125, List.of(
                "tdoc", "nid", "tipvinc", "top", "pais", "ciudad", "monto", "reest", "accost"));
        OBLIGATORIOS.put(FORMATO_2278, List.of("tdocb", "nitb", "pais", "clasebn", "vtotal"));
        OBLIGATORIOS.put(FORMATO_5253, List.of(
                "tinfo", "tdoc", "nid", "apl1", "nom1", "paina", "paire",
                "papj", "papjpd", "prupj", "prupjpd", "vtrupjbe", "vtprpj", "vtrupj"));

        VALORES_POR_DEFECTO.put(FORMATO_1003, Map.of());
        VALORES_POR_DEFECTO.put(FORMATO_1004, Map.of("pais", "1"));
        VALORES_POR_DEFECTO.put(FORMATO_1005, Map.of());
        VALORES_POR_DEFECTO.put(FORMATO_1006, Map.of());
        VALORES_POR_DEFECTO.put(FORMATO_1007, Map.of("pais", "1"));
        VALORES_POR_DEFECTO.put(FORMATO_1008, Map.of("pais", "1"));
        VALORES_POR_DEFECTO.put(FORMATO_1125, Map.of("pais", "1", "reest", "NO", "accost", "NO"));
        VALORES_POR_DEFECTO.put(FORMATO_2278, Map.of("pais", "1"));
        VALORES_POR_DEFECTO.put(FORMATO_5253, Map.of(
                "paina", "1", "paire", "1", "papj", "0", "papjpd", "0",
                "prupj", "0", "prupjpd", "0"));

        CONCEPTOS.put(FORMATO_1003, List.of(
                new ConceptoExogena(FORMATO_1003, "RET", "Retenciones en la fuente que le practicaron", 1),
                new ConceptoExogena(FORMATO_1003, "RET-DET", "Detalle de retenciones en la fuente", 2)));
        CONCEPTOS.put(FORMATO_1004, List.of(
                new ConceptoExogena(FORMATO_1004, "DT", "Descuentos tributarios solicitados", 1),
                new ConceptoExogena(FORMATO_1004, "DT-DET", "Detalle de descuentos tributarios solicitados", 2)));
        CONCEPTOS.put(FORMATO_1005, List.of(
                new ConceptoExogena(FORMATO_1005, "IVAD", "Impuesto a las Ventas por Pagar (Descontable)", 1),
                new ConceptoExogena(FORMATO_1005, "IVAD-DET", "Detalle del IVA descontable", 2)));
        CONCEPTOS.put(FORMATO_1006, List.of(
                new ConceptoExogena(FORMATO_1006, "IVAG", "Impuestos a las Ventas por Pagar (Generado)", 1),
                new ConceptoExogena(FORMATO_1006, "IVAG-DET", "Detalle del IVA generado", 2)));
        CONCEPTOS.put(FORMATO_1007, List.of(
                new ConceptoExogena(FORMATO_1007, "IR", "Ingresos recibidos", 1),
                new ConceptoExogena(FORMATO_1007, "IR-DET", "Detalle de ingresos recibidos", 2)));
        CONCEPTOS.put(FORMATO_1008, List.of(
                new ConceptoExogena(FORMATO_1008, "CXC", "Saldos de cuentas por cobrar", 1),
                new ConceptoExogena(FORMATO_1008, "CXC-DET", "Detalle de saldos de cuentas por cobrar", 2)));
        CONCEPTOS.put(FORMATO_1125, List.of(
                new ConceptoExogena(FORMATO_1125, "PT", "Declaracion informativa individual de precios de transferencia", 1),
                new ConceptoExogena(FORMATO_1125, "PT-ANEXO", "Informacion anexa de precios de transferencia", 2)));
        CONCEPTOS.put(FORMATO_2278, List.of(
                new ConceptoExogena(FORMATO_2278, "BE", "Compra de bonos electronicos", 1),
                new ConceptoExogena(FORMATO_2278, "BE-DET", "Detalle de bonos electronicos", 2)));
        CONCEPTOS.put(FORMATO_5253, List.of(
                new ConceptoExogena(FORMATO_5253, "BF", "Beneficiarios efectivos", 1),
                new ConceptoExogena(FORMATO_5253, "BF-DET", "Detalle de beneficiarios efectivos", 2)));

        for (Map.Entry<String, List<String>> entrada : CAMPOS.entrySet()) {
            Map<String, String> alias = new LinkedHashMap<>();
            for (String campo : entrada.getValue()) {
                alias.put(normalizar(campo), campo);
            }
            ALIAS.put(entrada.getKey(), alias);
        }

        alias(FORMATO_1004, "cpt", "CPT", "CODIGO_CONCEPTO", "CODIGOCONCEPTO");
        alias(FORMATO_1004, "tdoc", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TDOCUMENTO");
        alias(FORMATO_1004, "nit", "NIT", "NID", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_1004, "pap", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_1004, "sap", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_1004, "pno", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_1004, "ono", "NOMBRE2", "OTROS_NOMBRES", "SEGUNDO_NOMBRE");
        alias(FORMATO_1004, "raz", "RAZON_SOCIAL");
        alias(FORMATO_1004, "dir", "DIRECCION");
        alias(FORMATO_1004, "dpto", "DEPARTAMENTO");
        alias(FORMATO_1004, "mun", "MUNICIPIO", "CIUDAD");
        alias(FORMATO_1004, "pais", "PAIS");
        alias(FORMATO_1004, "email", "CORREO", "CORREO_ELECTRONICO");
        alias(FORMATO_1004, "vdesc", "VALOR", "VALOR_TOTAL", "VALOR_DESCUENTO", "DESCUENTO");
        alias(FORMATO_1004, "vdescsol", "VALOR_SOLICITADO", "DESCUENTO_SOLICITADO",
                "VALOR_DESCUENTO_SOLICITADO");

        alias(FORMATO_1005, "tdoc", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TDOCUMENTO");
        alias(FORMATO_1005, "nid", "NIT", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_1005, "dv", "DIGITO_VERIFICACION", "DIGITODEVERIFICACION");
        alias(FORMATO_1005, "apl1", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_1005, "apl2", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_1005, "nom1", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_1005, "nom2", "NOMBRE2", "SEGUNDO_NOMBRE");
        alias(FORMATO_1005, "raz", "RAZON_SOCIAL");
        alias(FORMATO_1005, "vimp", "VALOR", "VALOR_IMPUESTO", "IMPUESTO_DESCONTABLE");
        alias(FORMATO_1005, "ivade", "IVA_DEVOLUCIONES", "DEVOLUCIONES_IVA");
        alias(FORMATO_1005, "ivavcg", "IVA_VENTAS_CANCELADAS", "VENTAS_CANCELADAS_IVA");

        alias(FORMATO_1006, "tdoc", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TDOCUMENTO");
        alias(FORMATO_1006, "nid", "NIT", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_1006, "dv", "DIGITO_VERIFICACION", "DIGITODEVERIFICACION");
        alias(FORMATO_1006, "apl1", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_1006, "apl2", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_1006, "nom1", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_1006, "nom2", "NOMBRE2", "SEGUNDO_NOMBRE");
        alias(FORMATO_1006, "raz", "RAZON_SOCIAL");
        alias(FORMATO_1006, "imp", "VALOR", "VALOR_IMPUESTO", "IMPUESTO_GENERADO", "IVA_GENERADO");
        alias(FORMATO_1006, "iva", "IVA", "VALOR_IVA", "IMPUESTO_IVA", "IVA_DEVOLUCIONES");
        alias(FORMATO_1006, "icon", "IMPUESTO_CONSUMO", "IMPUESTO_CONSUMO_PRODUCTOS");

        alias(FORMATO_1007, "cpt", "CPT", "CODIGO_CONCEPTO", "CODIGOCONCEPTO");
        alias(FORMATO_1007, "tdoc", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TDOCUMENTO");
        alias(FORMATO_1007, "nid", "NIT", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_1007, "apl1", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_1007, "apl2", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_1007, "nom1", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_1007, "nom2", "NOMBRE2", "OTROS_NOMBRES", "SEGUNDO_NOMBRE");
        alias(FORMATO_1007, "raz", "RAZON_SOCIAL");
        alias(FORMATO_1007, "pais", "PAIS");
        alias(FORMATO_1007, "ibru", "INGRESOS_BRUTOS_RECIBIDOS", "INGRESOS_BRUTOS", "INGRESOS_RECIBIDOS",
                "VALOR_INGRESO", "VALOR");
        alias(FORMATO_1007, "dred", "DEVOLUCIONES_REBAJAS_DESCUENTOS", "DEVOLUCIONES", "REBAJAS_DESCUENTOS",
                "DESCUENTOS", "VALOR_DEVOLUCION");

        alias(FORMATO_1008, "cpt", "CPT", "CODIGO_CONCEPTO", "CODIGOCONCEPTO");
        alias(FORMATO_1008, "tdoc", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TDOCUMENTO");
        alias(FORMATO_1008, "nid", "NIT", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_1008, "dv", "DIGITO_VERIFICACION", "DIGITODEVERIFICACION");
        alias(FORMATO_1008, "apl1", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_1008, "apl2", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_1008, "nom1", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_1008, "nom2", "NOMBRE2", "OTROS_NOMBRES", "SEGUNDO_NOMBRE");
        alias(FORMATO_1008, "raz", "RAZON_SOCIAL");
        alias(FORMATO_1008, "dir", "DIRECCION");
        alias(FORMATO_1008, "dpto", "DEPARTAMENTO");
        alias(FORMATO_1008, "mun", "MUNICIPIO", "CIUDAD");
        alias(FORMATO_1008, "pais", "PAIS");
        alias(FORMATO_1008, "sal", "SALDO", "SALDO_CXC", "SALDO_CUENTAS_POR_COBRAR",
                "VALOR_SALDO", "VALOR");

        alias(FORMATO_1003, "cpt", "CPT", "CODIGO_CONCEPTO", "CODIGOCONCEPTO");
        alias(FORMATO_1003, "tdoc", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TDOCUMENTO");
        alias(FORMATO_1003, "nid", "NIT", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_1003, "dv", "DIGITO_VERIFICACION", "DIGITODEVERIFICACION");
        alias(FORMATO_1003, "apl1", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_1003, "apl2", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_1003, "nom1", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_1003, "nom2", "NOMBRE2", "SEGUNDO_NOMBRE");
        alias(FORMATO_1003, "raz", "RAZON_SOCIAL");
        alias(FORMATO_1003, "dir", "DIRECCION");
        alias(FORMATO_1003, "dpto", "DEPARTAMENTO");
        alias(FORMATO_1003, "mcpo", "MUNICIPIO", "CIUDAD");
        alias(FORMATO_1003, "valor", "VALOR", "VALOR_PAGO", "BASE_IMPONIBLE");
        alias(FORMATO_1003, "ret", "RETENCION", "RETENCION_RENTA", "VALOR_RETENCION");

        alias(FORMATO_1125, "tdoc", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TDOCUMENTO");
        alias(FORMATO_1125, "nid", "NIT", "IDENTIFICACION", "NUMERO_IDENTIFICACION", "NUMEROIDENTIFICACION");
        alias(FORMATO_1125, "apl1", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_1125, "apl2", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_1125, "nom1", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_1125, "nom2", "NOMBRE2", "SEGUNDO_NOMBRE");
        alias(FORMATO_1125, "raz", "RAZON_SOCIAL");
        alias(FORMATO_1125, "monto", "VALOR", "VALOR_PAGO", "BASE_IMPONIBLE");
        alias(FORMATO_1125, "ciudad", "CIUDAD", "MUNICIPIO");

        alias(FORMATO_2278, "tdocb", "TDOC", "TIPO_DOCUMENTO", "TIPODOCUMENTO", "TIPO_DOCUMENTO_BENEFICIARIO");
        alias(FORMATO_2278, "nitb", "NIT", "NID", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_2278, "pap", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_2278, "sap", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_2278, "pno", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_2278, "ono", "NOMBRE2", "SEGUNDO_NOMBRE");
        alias(FORMATO_2278, "raz", "RAZON_SOCIAL");
        alias(FORMATO_2278, "clasebn", "CLASE_BONO");
        alias(FORMATO_2278, "vtotal", "VALOR", "VALOR_TOTAL", "VALOR_PAGO");
        alias(FORMATO_2278, "email", "CORREO", "CORREO_ELECTRONICO");

        alias(FORMATO_5253, "nid", "NIT", "IDENTIFICACION", "NUMERO_IDENTIFICACION");
        alias(FORMATO_5253, "apl1", "APELLIDO1", "PRIMER_APELLIDO");
        alias(FORMATO_5253, "apl2", "APELLIDO2", "SEGUNDO_APELLIDO");
        alias(FORMATO_5253, "nom1", "NOMBRE1", "PRIMER_NOMBRE");
        alias(FORMATO_5253, "nom2", "NOMBRE2", "SEGUNDO_NOMBRE");
        alias(FORMATO_5253, "fena", "FECHA_NACIMIENTO");
        alias(FORMATO_5253, "paina", "NACIONALIDAD");
        alias(FORMATO_5253, "paire", "PAIS_RESIDENCIA", "RESIDENCIA");
        alias(FORMATO_5253, "email", "CORREO", "CORREO_ELECTRONICO");
        alias(FORMATO_5253, "vtrupjbe", "VALOR_BENEFICIARIO");
        alias(FORMATO_5253, "vtprpj", "VALOR_PARTICIPACION");
        alias(FORMATO_5253, "vtrupj", "VALOR_TOTAL", "VALOR");
    }

    public static List<String> encabezados(String formato) {
        String codigo = validarFormato(formato);
        return CAMPOS.get(codigo).stream()
                .map(campo -> campo.toUpperCase(Locale.ROOT))
                .toList();
    }

    public List<ConceptoExogena> conceptos(String formato) {
        String codigo = validarFormato(formato);
        return List.copyOf(CONCEPTOS.get(codigo));
    }

    public DocumentoExogena mapear(String formato, JsonNode datos, CabeceraExogena cabecera) {
        String codigo = validarFormato(formato);
        if (cabecera == null || datos == null || !datos.isObject()) {
            throw new IllegalArgumentException("Datos incompletos para generar el formato " + codigo);
        }
        JsonNode anio = datos.get("anioGravable");
        if (anio != null && anio.isNumber() && anio.asInt() != cabecera.anio()) {
            throw new IllegalArgumentException("El año de los datos no coincide con la cabecera del formato " + codigo);
        }
        JsonNode filas = datos.get("filas");
        if (filas == null || !filas.isArray() || filas.isEmpty()) {
            throw new IllegalArgumentException("El formato " + codigo + " requiere al menos una fila");
        }
        if (filas.size() > LIMITE_REGISTROS.get(codigo)) {
            throw new IllegalArgumentException("El formato " + codigo + " admite máximo "
                    + LIMITE_REGISTROS.get(codigo) + " registros");
        }

        int codCpt = codigoConcepto(codigo, datos, cabecera);
        List<RegistroExogena> registros = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < filas.size(); i++) {
            JsonNode fila = filas.get(i);
            Map<String, String> atributos = mapearFila(codigo, fila, i + 1, cabecera, codCpt);
            validarObligatorios(codigo, atributos, i + 1);
            String valor = atributos.get(ATRIBUTO_TOTAL.get(codigo));
            if (valor != null && !valor.isBlank()) {
                total = total.add(new BigDecimal(valor));
            }
            registros.add(new RegistroExogena(i + 1, Collections.unmodifiableMap(atributos)));
        }

        return new DocumentoExogena(
                codigo,
                cabecera.version(),
                cabecera.anio(),
                codCpt,
                cabecera.numEnvio(),
                cabecera.fecEnvio(),
                cabecera.fecInicial(),
                cabecera.fecFinal(),
                total.stripTrailingZeros().toPlainString(),
                registros.size(),
                ELEMENTOS.get(codigo),
                List.copyOf(registros));
    }

    private Map<String, String> mapearFila(
            String formato, JsonNode fila, int linea, CabeceraExogena cabecera, int codCpt) {
        if (fila == null || !fila.isObject()) {
            throw new IllegalArgumentException("Fila " + linea + " del formato " + formato + " no es un objeto");
        }
        Map<String, String> atributos = new LinkedHashMap<>();
        Iterator<Map.Entry<String, JsonNode>> campos = fila.fields();
        while (campos.hasNext()) {
            Map.Entry<String, JsonNode> entry = campos.next();
            String campo = ALIAS.get(formato).get(normalizar(entry.getKey()));
            if (campo == null || entry.getValue().isNull()) {
                continue;
            }
            String valor = limpiar(campo, entry.getValue().asText(), linea);
            if (valor != null && !valor.isBlank()) {
                atributos.put(campo, valor);
            }
        }
        VALORES_POR_DEFECTO.get(formato).forEach(atributos::putIfAbsent);
        if (FORMATO_5253.equals(formato)) {
            atributos.putIfAbsent("fein", cabecera.fecInicial());
            atributos.putIfAbsent("fefi", cabecera.fecFinal());
        }
        if (CAMPOS.get(formato).contains("cpt")) {
            atributos.putIfAbsent("cpt", String.valueOf(codCpt));
        }
        return atributos;
    }

    private void validarObligatorios(String formato, Map<String, String> atributos, int linea) {
        for (String campo : OBLIGATORIOS.get(formato)) {
            String valor = atributos.get(campo);
            if (valor == null || valor.isBlank()) {
                throw new IllegalArgumentException("Fila " + linea + " del formato " + formato
                        + " sin campo obligatorio " + campo);
            }
        }
    }

    private int codigoConcepto(String formato, JsonNode datos, CabeceraExogena cabecera) {
        String concepto = cabecera.concepto();
        if ((concepto == null || concepto.isBlank()) && datos.path("filas").isArray()
                && !datos.path("filas").isEmpty()) {
            JsonNode primera = datos.path("filas").get(0);
            if (primera.isObject()) {
                Iterator<Map.Entry<String, JsonNode>> campos = primera.fields();
                while (campos.hasNext()) {
                    Map.Entry<String, JsonNode> entry = campos.next();
                    String clave = normalizar(entry.getKey());
                    if ("CONCEPTO".equals(clave) || "CODIGOCONCEPTO".equals(clave)
                            || "CONCEPTOCONTABLE".equals(clave)) {
                        concepto = entry.getValue().asText();
                        break;
                    }
                }
            }
        }
        List<ConceptoExogena> disponibles = CONCEPTOS.get(formato);
        if (concepto == null || concepto.isBlank()) {
            return disponibles.get(0).codCpt();
        }
        String buscado = normalizar(concepto);
        for (ConceptoExogena item : disponibles) {
            if (buscado.equals(normalizar(item.codigo()))
                    || buscado.contains(normalizar(item.codigo()))
                    || normalizar(item.descripcion()).contains(buscado)) {
                return item.codCpt();
            }
        }
        throw new IllegalArgumentException("Concepto " + concepto + " no aplica al formato " + formato);
    }

    private String limpiar(String campo, String valor, int linea) {
        String resultado = valor == null ? "" : valor.trim();
        if (resultado.isBlank()) {
            return null;
        }
        if (ATRIBUTOS_IDENTIFICACION.contains(campo)) {
            return resultado.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        }
        if (ATRIBUTOS_SI_NO.contains(campo)) {
            String siNo = resultado.toUpperCase(Locale.ROOT);
            if (!"SI".equals(siNo) && !"NO".equals(siNo)) {
                throw new IllegalArgumentException("Fila " + linea + ": " + campo + " debe ser SI o NO");
            }
            return siNo;
        }
        if (ATRIBUTOS_ENTEROS.contains(campo) || ATRIBUTOS_DINERO.contains(campo)) {
            return soloDigitos(resultado, campo, linea);
        }
        if (ATRIBUTOS_FECHA.contains(campo)) {
            return fecha(resultado, campo, linea);
        }
        if ("dpto".equals(campo) || "mun".equals(campo) || "ifide".equals(campo)) {
            return resultado;
        }
        return resultado;
    }

    private String soloDigitos(String valor, String campo, int linea) {
        String digitos = valor.replaceAll("\\D", "");
        if (digitos.isEmpty()) {
            throw new IllegalArgumentException("Fila " + linea + ": " + campo + " debe ser numérico");
        }
        return digitos;
    }

    private String fecha(String valor, String campo, int linea) {
        try {
            return LocalDate.parse(valor, DateTimeFormatter.ISO_LOCAL_DATE).toString();
        } catch (DateTimeParseException ignorado) {
            try {
                return LocalDate.parse(valor, DateTimeFormatter.ofPattern("dd/MM/yyyy")).toString();
            } catch (DateTimeParseException ignoradoTambien) {
                try {
                    return LocalDate.parse(valor, DateTimeFormatter.ofPattern("yyyy/MM/dd")).toString();
                } catch (DateTimeParseException ex) {
                    throw new IllegalArgumentException("Fila " + linea + ": " + campo
                            + " debe tener formato YYYY-MM-DD", ex);
                }
            }
        }
    }

    private static void alias(String formato, String campo, String... nombres) {
        Map<String, String> alias = ALIAS.get(formato);
        for (String nombre : nombres) {
            alias.put(normalizar(nombre), campo);
        }
    }

    private static String validarFormato(String formato) {
        String codigo = formato == null ? "" : formato.trim();
        if (!CAMPOS.containsKey(codigo)) {
            throw new IllegalArgumentException("Formato exógena oficial no soportado: " + codigo);
        }
        return codigo;
    }

    private static String normalizar(String valor) {
        if (valor == null) {
            return "";
        }
        String sinAcentos = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }
}
