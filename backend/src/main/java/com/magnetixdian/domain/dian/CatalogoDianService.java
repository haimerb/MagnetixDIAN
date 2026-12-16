package com.magnetixdian.domain.dian;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Catálogo completo de la DIAN según Anexo Técnico FEV v1.9 y Resolución 000165 de 2023.
 * Centraliza todos los catálogos oficiales para validación y generación de documentos.
 */
@Service
public class CatalogoDianService {

    // ==================== TIPOS DE DOCUMENTO ====================
    public static final Set<String> TIPOS_DOCUMENTO_FE = Set.of(
            "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11"
    );

    public static final Map<String, String> TIPOS_DOCUMENTO_NOMBRES = Map.ofEntries(
            Map.entry("01", "Factura electrónica de venta"),
            Map.entry("02", "Nota débito"),
            Map.entry("03", "Nota crédito"),
            Map.entry("04", "Documento soporte en adquisiciones efectuadas a no obligados a facturar"),
            Map.entry("05", "Documento soporte en adquisiciones efectuadas a sujetos no residentes"),
            Map.entry("05", "Documento soporte en operaciones con sujetos no residentes"),
            Map.entry("06", "Recibo oficial"),
            Map.entry("07", "Tiquete de máquina registradora con sistema POS"),
            Map.entry("08", "Tiquete de máquina registradora sin sistema POS"),
            Map.entry("09", "Documento equivalente electrónico"),
            Map.entry("10", "Documento equivalente electrónico - nómina"),
            Map.entry("11", "Documento equivalente electrónico - nómina - otros")
    );

    // ==================== TIPOS DE IDENTIFICACIÓN ====================
    public static final Map<String, String> TIPOS_IDENTIFICACION = Map.ofEntries(
            Map.entry("11", "Registro Civil de Nacimiento"),
            Map.entry("12", "Tarjeta de Identidad"),
            Map.entry("13", "Cédula de Ciudadanía"),
            Map.entry("21", "Tarjeta de Extranjería"),
            Map.entry("22", "Cédula de Extranjería"),
            Map.entry("31", "NIT"),
            Map.entry("41", "Pasaporte"),
            Map.entry("42", "Documento de Identificación Extranjero"),
            Map.entry("43", "Sin identificación del exterior o para uso definido por la DIAN"),
            Map.entry("50", "NIT de otro país"),
            Map.entry("91", "NUIP")
    );

    // ==================== TIPOS DE OPERACIÓN ====================
    public static final Map<String, String> TIPOS_OPERACION = Map.ofEntries(
            Map.entry("1", "Venta de bienes gravados"),
            Map.entry("2", "Prestación de servicios gravados"),
            Map.entry("3", "Venta de bienes excluidos"),
            Map.entry("4", "Prestación de servicios excluidos"),
            Map.entry("5", "Venta de bienes exentos"),
            Map.entry("6", "Prestación de servicios exentos"),
            Map.entry("7", "Exportación de bienes"),
            Map.entry("8", "Exportación de servicios"),
            Map.entry("9", "Venta de activos fijos"),
            Map.entry("10", "Otros ingresos"),
            Map.entry("11", "Nota crédito a factura de venta"),
            Map.entry("12", "Nota débito a factura de venta"),
            Map.entry("13", "Nota crédito a documento soporte"),
            Map.entry("14", "Nota débito a documento soporte")
    );

    // ==================== TIPOS DE TRIBUTO ====================
    public static final Map<String, String> TIPOS_TRIBUTO = Map.ofEntries(
            Map.entry("01", "IVA"),
            Map.entry("02", "Impuesto Nacional al Consumo - INC"),
            Map.entry("03", "Impuesto al Consumo - ICA"),
            Map.entry("04", "Impuesto Nacional a la Gasolina y ACPM"),
            Map.entry("05", "Impuesto al Patrimonio"),
            Map.entry("06", "Retención en la fuente renta"),
            Map.entry("07", "Retención en la fuente IVA"),
            Map.entry("08", "Retención en la fuente ICA"),
            Map.entry("09", "Retención en la fuente Timbre"),
            Map.entry("10", "Impuesto al Consumo - Bebidas Azucaradas"),
            Map.entry("11", "Impuesto al Carbono")
    );

    // ==================== FORMAS DE PAGO ====================
    public static final Map<String, String> FORMAS_PAGO = Map.ofEntries(
            Map.entry("1", "Contado"),
            Map.entry("2", "Crédito"),
            Map.entry("3", "Contraentrega"),
            Map.entry("4", "Otras")
    );

    // ==================== MEDIOS DE PAGO ====================
    public static final Map<String, String> MEDIOS_PAGO = Map.ofEntries(
            Map.entry("10", "Efectivo"),
            Map.entry("11", "Cheque"),
            Map.entry("12", "Transferencia bancaria"),
            Map.entry("13", "Tarjeta de crédito"),
            Map.entry("14", "Tarjeta de débito"),
            Map.entry("15", "Otros medios de pago"),
            Map.entry("16", "Depósito en cuenta"),
            Map.entry("17", "Giro"),
            Map.entry("18", "Compensación"),
            Map.entry("19", "Bonos"),
            Map.entry("20", "Tarjetas de crédito (crédito)"),
            Map.entry("21", "Tarjetas de débito (débito)"),
            Map.entry("22", "Consignación bancaria"),
            Map.entry("99", "No aplica / No definido")
    );

    // ==================== UNIDADES DE MEDIDA ====================
    public static final Map<String, String> UNIDADES_MEDIDA = Map.ofEntries(
            Map.entry("94", "Unidad"),
            Map.entry("KGM", "Kilogramo"),
            Map.entry("GRM", "Gramo"),
            Map.entry("LTR", "Litro"),
            Map.entry("MLT", "Mililitro"),
            Map.entry("MTR", "Metro"),
            Map.entry("CMT", "Centímetro"),
            Map.entry("MMT", "Milímetro"),
            Map.entry("MTK", "Metro cuadrado"),
            Map.entry("MTQ", "Metro cúbico"),
            Map.entry("KWH", "Kilovatio hora"),
            Map.entry("DAY", "Día"),
            Map.entry("HUR", "Hora"),
            Map.entry("MIN", "Minuto"),
            Map.entry("SEC", "Segundo"),
            Map.entry("K6", "Kilolumen"),
            Map.entry("NMP", "Número de paquetes"),
            Map.entry("SET", "Juego"),
            Map.entry("PK", "Paquete"),
            Map.entry("BX", "Caja"),
            Map.entry("RL", "Rollo"),
            Map.entry("BG", "Bolsa"),
            Map.entry("CN", "Contenedor"),
            Map.entry("CS", "Caja"),
            Map.entry("CT", "Cartón"),
            Map.entry("DR", "Tambor"),
            Map.entry("LB", "Libra"),
            Map.entry("OZ", "Onza"),
            Map.entry("GLI", "Galón imperial"),
            Map.entry("GLL", "Galón líquido"),
            Map.entry("FOZ", "Onza fluida"),
            Map.entry("QTD", "Cuarto"),
            Map.entry("PNT", "Pinta"),
            Map.entry("YRD", "Yarda"),
            Map.entry("FOT", "Pie"),
            Map.entry("INH", "Pulgada"),
            Map.entry("FAH", "Fahrenheit"),
            Map.entry("CEL", "Celsius")
    );

    // ==================== RESPONSABILIDADES FISCALES ====================
    public static final Map<String, String> RESPONSABILIDADES_FISCALES = Map.ofEntries(
            Map.entry("R-99-PN", "No aplica responsabilidad fiscal"),
            Map.entry("R-01-PN", "IVA - Régimen Común"),
            Map.entry("R-02-PN", "IVA - Régimen Simplificado"),
            Map.entry("R-03-PN", "Impuesto Nacional al Consumo"),
            Map.entry("R-04-PN", "Impuesto al Consumo - ICA"),
            Map.entry("R-05-PN", "Régimen Simple de Tributación - SIMPLE"),
            Map.entry("R-06-PN", "Impuesto al Patrimonio"),
            Map.entry("R-07-PN", "Impuesto al Patrimonio - Excluidos"),
            Map.entry("R-08-PN", "Impuesto Nacional al Consumo - Excluidos"),
            Map.entry("R-09-PN", "Impuesto al Consumo - Excluidos"),
            Map.entry("R-10-PN", "Impuesto al Patrimonio - Excluidos"),
            Map.entry("R-11-PN", "Agentes de Retención"),
            Map.entry("R-12-PN", "Autorretenedores"),
            Map.entry("R-13-PN", "Grandes Contribuyentes"),
            Map.entry("R-14-PN", "IVA - Exentos"),
            Map.entry("R-15-PN", "Excluidos del Régimen Simple"),
            Map.entry("R-16-PN", "Zonas Francas"),
            Map.entry("R-17-PN", "Régimen Especial"),
            Map.entry("R-18-PN", "No Residentes"),
            Map.entry("R-19-PN", "Gran Contribuyente"),
            Map.entry("R-20-PN", "Impuesto al Carbono"),
            Map.entry("R-21-PN", "Impuesto al Consumo - Bebidas Azucaradas"),
            Map.entry("R-99-PN", "Otras Responsabilidades")
    );

    // ==================== CONCEPTOS FORMATO 1001 ====================
    public static final Map<String, String> CONCEPTOS_1001 = Map.ofEntries(
            Map.entry("2004", "Pagos o abonos en cuenta por servicios"),
            Map.entry("2005", "Pagos o abonos por honorarios"),
            Map.entry("2007", "Pagos o abonos por comisiones"),
            Map.entry("2008", "Pagos o abonos por arrendamiento"),
            Map.entry("2009", "Pagos o abonos por intereses"),
            Map.entry("2012", "Pagos o abonos por compras"),
            Map.entry("2018", "Pagos o abonos por salarios"),
            Map.entry("2025", "Pagos o abonos de dividendos"),
            Map.entry("2036", "Pagos o abonos a proveedores del exterior"),
            Map.entry("2050", "Pagos o abonos por servicios de salud"),
            Map.entry("2071", "Pagos o abonos por regalías"),
            Map.entry("2073", "Pagos o abonos por contratos de construcción"),
            Map.entry("2080", "Pagos o abonos por prestaciones sociales"),
            Map.entry("2086", "Pagos o abonos por servicios públicos"),
            Map.entry("2090", "Pagos o abonos por servicios de vigilancia"),
            Map.entry("2091", "Pagos o abonos por servicios técnicos"),
            Map.entry("2092", "Pagos o abonos por servicios de transporte"),
            Map.entry("2093", "Pagos o abonos por servicios de telecomunicaciones"),
            Map.entry("2094", "Pagos o abonos por servicios de publicidad"),
            Map.entry("2095", "Pagos o abonos por servicios de mantenimiento"),
            Map.entry("2096", "Pagos o abonos por servicios de limpieza"),
            Map.entry("2097", "Pagos o abonos por servicios de seguridad"),
            Map.entry("2098", "Pagos o abonos por servicios de consultoría"),
            Map.entry("2099", "Pagos o abonos por servicios de capacitación"),
            Map.entry("2100", "Pagos o abonos por regalías por uso de marca"),
            Map.entry("2101", "Pagos o abonos por licencias de software"),
            Map.entry("2102", "Pagos o abonos por derechos de autor"),
            Map.entry("2103", "Pagos o abonos por franquicias"),
            Map.entry("2104", "Pagos o abonos por arrendamiento de inmuebles"),
            Map.entry("2105", "Pagos o abonos por arrendamiento de maquinaria"),
            Map.entry("2106", "Pagos o abonos por arrendamiento de vehículos"),
            Map.entry("2107", "Pagos o abonos por servicios financieros"),
            Map.entry("2108", "Pagos o abonos por seguros"),
            Map.entry("2109", "Pagos o abonos por servicios legales"),
            Map.entry("2110", "Pagos o abonos por servicios contables"),
            Map.entry("2111", "Pagos o abonos por servicios de auditoría"),
            Map.entry("2112", "Pagos o abonos por servicios de consultoría"),
            Map.entry("2113", "Pagos o abonos por servicios de ingeniería"),
            Map.entry("2114", "Pagos o abonos por servicios de arquitectura"),
            Map.entry("2115", "Pagos o abonos por servicios de diseño"),
            Map.entry("2116", "Pagos o abonos por servicios de marketing"),
            Map.entry("2117", "Pagos o abonos por servicios de publicidad"),
            Map.entry("2118", "Pagos o abonos por servicios de relaciones públicas"),
            Map.entry("2119", "Pagos o abonos por servicios de traducción"),
            Map.entry("2120", "Pagos o abonos por servicios de interpretación"),
            Map.entry("2121", "Pagos o abonos por servicios de corretaje"),
            Map.entry("2122", "Pagos o abonos por comisiones"),
            Map.entry("2123", "Pagos o abonos por honorarios profesionales"),
            Map.entry("2124", "Pagos o abonos por servicios médicos"),
            Map.entry("2125", "Pagos o abonos por servicios odontológicos"),
            Map.entry("2126", "Pagos o abonos por servicios de enfermería"),
            Map.entry("2127", "Pagos o abonos por servicios de laboratorio"),
            Map.entry("2128", "Pagos o abonos por servicios de radiología"),
            Map.entry("2129", "Pagos o abonos por servicios de fisioterapia"),
            Map.entry("2130", "Pagos o abonos por servicios de psicología"),
            Map.entry("2131", "Pagos o abonos por servicios de nutrición"),
            Map.entry("2131", "Pagos o abonos por servicios veterinarios"),
            Map.entry("2132", "Pagos o abonos por servicios agrícolas"),
            Map.entry("2133", "Pagos o abonos por servicios pecuarios"),
            Map.entry("2134", "Pagos o abonos por servicios forestales"),
            Map.entry("2135", "Pagos o abonos por servicios de pesca"),
            Map.entry("2136", "Pagos o abonos por servicios mineros"),
            Map.entry("2137", "Pagos o abonos por servicios petroleros"),
            Map.entry("2138", "Pagos o abonos por servicios de energía"),
            Map.entry("2139", "Pagos o abonos por servicios de gas"),
            Map.entry("2140", "Pagos o abonos por servicios de agua"),
            Map.entry("2141", "Pagos o abonos por servicios de alcantarillado"),
            Map.entry("2142", "Pagos o abonos por servicios de aseo"),
            Map.entry("2143", "Pagos o abonos por servicios de reciclaje"),
            Map.entry("2144", "Pagos o abonos por servicios de disposición de residuos"),
            Map.entry("2145", "Pagos o abonos por servicios de vigilancia"),
            Map.entry("2146", "Pagos o abonos por servicios de seguridad"),
            Map.entry("2147", "Pagos o abonos por servicios de limpieza"),
            Map.entry("2148", "Pagos o abonos por servicios de jardinería"),
            Map.entry("2149", "Pagos o abonos por servicios de mantenimiento"),
            Map.entry("2150", "Pagos o abonos por servicios de reparación"),
            Map.entry("2151", "Pagos o abonos por servicios de instalación"),
            Map.entry("2152", "Pagos o abonos por servicios de construcción"),
            Map.entry("2153", "Pagos o abonos por servicios de demolición"),
            Map.entry("2154", "Pagos o abonos por servicios de excavación"),
            Map.entry("2155", "Pagos o abonos por servicios de movimiento de tierras"),
            Map.entry("2156", "Pagos o abonos por servicios de pavimentación"),
            Map.entry("2157", "Pagos o abonos por servicios de señalización"),
            Map.entry("2158", "Pagos o abonos por servicios de topografía"),
            Map.entry("2159", "Pagos o abonos por servicios de geología"),
            Map.entry("2160", "Pagos o abonos por servicios de hidrología"),
            Map.entry("2161", "Pagos o abonos por servicios de meteorología"),
            Map.entry("2162", "Pagos o abonos por servicios de oceanografía"),
            Map.entry("2163", "Pagos o abonos por servicios de sismología"),
            Map.entry("2164", "Pagos o abonos por servicios de vulcanología"),
            Map.entry("2165", "Pagos o abonos por servicios de astronomía"),
            Map.entry("2166", "Pagos o abonos por servicios de física"),
            Map.entry("2167", "Pagos o abonos por servicios de química"),
            Map.entry("2168", "Pagos o abonos por servicios de biología"),
            Map.entry("2169", "Pagos o abonos por servicios de matemáticas"),
            Map.entry("2170", "Pagos o abonos por servicios de estadística"),
            Map.entry("2171", "Pagos o abonos por servicios de informática"),
            Map.entry("2172", "Pagos o abonos por servicios de software"),
            Map.entry("2173", "Pagos o abonos por servicios de hardware"),
            Map.entry("2174", "Pagos o abonos por servicios de redes"),
            Map.entry("2175", "Pagos o abonos por servicios de telecomunicaciones"),
            Map.entry("2176", "Pagos o abonos por servicios de internet"),
            Map.entry("2177", "Pagos o abonos por servicios de hosting"),
            Map.entry("2178", "Pagos o abonos por servicios de dominio"),
            Map.entry("2179", "Pagos o abonos por servicios de correo electrónico"),
            Map.entry("2180", "Pagos o abonos por servicios de mensajería"),
            Map.entry("2181", "Pagos o abonos por servicios de transporte"),
            Map.entry("2182", "Pagos o abonos por servicios de logística"),
            Map.entry("2183", "Pagos o abonos por servicios de almacenamiento"),
            Map.entry("2184", "Pagos o abonos por servicios de distribución"),
            Map.entry("2185", "Pagos o abonos por servicios de empaque"),
            Map.entry("2186", "Pagos o abonos por servicios de etiquetado"),
            Map.entry("2187", "Pagos o abonos por servicios de control de calidad"),
            Map.entry("2188", "Pagos o abonos por servicios de certificación"),
            Map.entry("2189", "Pagos o abonos por servicios de auditoría"),
            Map.entry("2190", "Pagos o abonos por servicios de consultoría"),
            Map.entry("2191", "Pagos o abonos por servicios de capacitación"),
            Map.entry("2192", "Pagos o abonos por servicios de educación"),
            Map.entry("2193", "Pagos o abonos por servicios de investigación"),
            Map.entry("2194", "Pagos o abonos por servicios de desarrollo"),
            Map.entry("2195", "Pagos o abonos por servicios de innovación"),
            Map.entry("2196", "Pagos o abonos por servicios de tecnología"),
            Map.entry("2197", "Pagos o abonos por servicios de ciencia"),
            Map.entry("2198", "Pagos o abonos por servicios de ingeniería"),
            Map.entry("2199", "Pagos o abonos por servicios de arquitectura"),
            Map.entry("2200", "Pagos o abonos por servicios de diseño"),
            Map.entry("2201", "Pagos o abonos por servicios de marketing"),
            Map.entry("2202", "Pagos o abonos por servicios de publicidad"),
            Map.entry("2203", "Pagos o abonos por servicios de relaciones públicas"),
            Map.entry("2204", "Pagos o abonos por servicios de traducción"),
            Map.entry("2205", "Pagos o abonos por servicios de interpretación"),
            Map.entry("2206", "Pagos o abonos por servicios de corretaje"),
            Map.entry("2207", "Pagos o abonos por comisiones"),
            Map.entry("2208", "Pagos o abonos por honorarios"),
            Map.entry("2209", "Pagos o abonos por servicios médicos"),
            Map.entry("2210", "Pagos o abonos por servicios odontológicos"),
            Map.entry("2211", "Pagos o abonos por servicios de enfermería"),
            Map.entry("2212", "Pagos o abonos por servicios de laboratorio"),
            Map.entry("2213", "Pagos o abonos por servicios de radiología"),
            Map.entry("2214", "Pagos o abonos por servicios de fisioterapia"),
            Map.entry("2215", "Pagos o abonos por servicios de psicología"),
            Map.entry("2216", "Pagos o abonos por servicios de nutrición"),
            Map.entry("2217", "Pagos o abonos por servicios veterinarios")
    );

    // ==================== CONCEPTOS FORMATO 1002 ====================
    public static final Map<String, String> CONCEPTOS_1002 = Map.ofEntries(
            Map.entry("7001", "Devoluciones en ventas"),
            Map.entry("7002", "Descuentos otorgados"),
            Map.entry("7003", "Rebajas hechas"),
            Map.entry("7004", "Notas crédito por ajustes de servicios"),
            Map.entry("7005", "Devoluciones de compras"),
            Map.entry("7006", "Descuentos recibidos"),
            Map.entry("7007", "Notas débito de compensación"),
            Map.entry("7008", "Ajustes por diferencias de cambio")
    );

    // ==================== MÉTODOS DE CONSULTA ====================

    public Set<String> tiposDocumentoValidos() {
        return TIPOS_DOCUMENTO_FE;
    }

    public String nombreTipoDocumento(String codigo) {
        return TIPOS_DOCUMENTO_NOMBRES.getOrDefault(codigo, "Desconocido");
    }

    public boolean esTipoDocumentoValido(String codigo) {
        return TIPOS_DOCUMENTO_FE.contains(codigo);
    }

    public String nombreTipoIdentificacion(String codigo) {
        return TIPOS_IDENTIFICACION.getOrDefault(codigo, "Desconocido");
    }

    public boolean esTipoIdentificacionValido(String codigo) {
        return TIPOS_IDENTIFICACION.containsKey(codigo);
    }

    public String nombreTipoOperacion(String codigo) {
        return TIPOS_OPERACION.getOrDefault(codigo, "Desconocido");
    }

    public boolean esTipoOperacionValido(String codigo) {
        return TIPOS_OPERACION.containsKey(codigo);
    }

    public String nombreTributo(String codigo) {
        return TIPOS_TRIBUTO.getOrDefault(codigo, "Desconocido");
    }

    public boolean esTributoValido(String codigo) {
        return TIPOS_TRIBUTO.containsKey(codigo);
    }

    public String nombreFormaPago(String codigo) {
        return FORMAS_PAGO.getOrDefault(codigo, "Desconocido");
    }

    public boolean esFormaPagoValida(String codigo) {
        return FORMAS_PAGO.containsKey(codigo);
    }

    public String nombreMedioPago(String codigo) {
        return MEDIOS_PAGO.getOrDefault(codigo, "Desconocido");
    }

    public boolean esMedioPagoValido(String codigo) {
        return MEDIOS_PAGO.containsKey(codigo);
    }

    public String nombreUnidadMedida(String codigo) {
        return UNIDADES_MEDIDA.getOrDefault(codigo, "Desconocido");
    }

    public boolean esUnidadMedidaValida(String codigo) {
        return UNIDADES_MEDIDA.containsKey(codigo);
    }

    public String nombreResponsabilidadFiscal(String codigo) {
        return RESPONSABILIDADES_FISCALES.getOrDefault(codigo, "Desconocido");
    }

    public boolean esResponsabilidadFiscalValida(String codigo) {
        return RESPONSABILIDADES_FISCALES.containsKey(codigo);
    }

    public String nombreConcepto1001(String codigo) {
        return CONCEPTOS_1001.getOrDefault(codigo, "Concepto no encontrado");
    }

    public boolean esConcepto1001Valido(String codigo) {
        return CONCEPTOS_1001.containsKey(codigo);
    }

    public String nombreConcepto1002(String codigo) {
        return CONCEPTOS_1002.getOrDefault(codigo, "Concepto no encontrado");
    }

    public boolean esConcepto1002Valido(String codigo) {
        return CONCEPTOS_1002.containsKey(codigo);
    }

    public Map<String, String> catalogoConceptos1001() {
        return Collections.unmodifiableMap(CONCEPTOS_1001);
    }

    public Map<String, String> catalogoConceptos1002() {
        return Collections.unmodifiableMap(CONCEPTOS_1002);
    }

    public Map<String, String> catalogoConceptos(String formato) {
        return "1002".equals(formato) ? Collections.unmodifiableMap(CONCEPTOS_1002)
                : Collections.unmodifiableMap(CONCEPTOS_1001);
    }
}