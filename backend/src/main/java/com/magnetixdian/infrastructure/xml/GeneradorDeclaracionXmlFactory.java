package com.magnetixdian.infrastructure.xml;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Fábrica para obtener el generador XML apropiado según el código de impuesto.
 * <p>
 * Códigos soportados:
 * <ul>
 *   <li>'01' - IVA</li>
 *   <li>'05' - Retención en la Fuente</li>
 *   <li>'06' - Retención IVA</li>
 *   <li>'07' - Retención ICA</li>
 * </ul>
 */
@Component
public class GeneradorDeclaracionXmlFactory {

    private final Map<String, GeneradorXmlDeclaracion> generadores;

    public GeneradorDeclaracionXmlFactory(
            GeneradorXmlDeclaracionIva ivaGenerator,
            GeneradorXmlDeclaracionRetencionFuente retencionFuenteGenerator,
            GeneradorXmlDeclaracionRetencionIva retencionIvaGenerator,
            GeneradorXmlDeclaracionRetencionIca retencionIcaGenerator) {
        this.generadores = Map.of(
                "01", ivaGenerator,
                "05", retencionFuenteGenerator,
                "06", retencionIvaGenerator,
                "07", retencionIcaGenerator
        );
    }

    /**
     * Obtiene el generador para el código de impuesto dado.
     *
     * @param impuestoCodigo código del impuesto ('01', '05', '06', '07')
     * @return generador correspondiente
     * @throws IllegalArgumentException si el código no es soportado
     */
    public GeneradorXmlDeclaracion getGenerador(String impuestoCodigo) {
        GeneradorXmlDeclaracion generador = generadores.get(impuestoCodigo);
        if (generador == null) {
            throw new IllegalArgumentException("Código de impuesto no soportado: " + impuestoCodigo +
                    ". Códigos válidos: 01 (IVA), 05 (Retención Fuente), 06 (Retención IVA), 07 (Retención ICA)");
        }
        return generador;
    }

    /**
     * Verifica si un código de impuesto es soportado.
     *
     * @param impuestoCodigo código del impuesto
     * @return true si es soportado
     */
    public boolean esSoportado(String impuestoCodigo) {
        return generadores.containsKey(impuestoCodigo);
    }
}