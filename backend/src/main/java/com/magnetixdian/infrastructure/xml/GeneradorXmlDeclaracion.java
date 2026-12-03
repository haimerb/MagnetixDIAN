package com.magnetixdian.infrastructure.xml;

import com.magnetixdian.infrastructure.persistence.DeclaracionImpuestoJpa;

/**
 * Interfaz común para los generadores de XML de declaraciones de impuestos.
 */
public interface GeneradorXmlDeclaracion {

    /**
     * Genera el XML de la declaración.
     *
     * @param declaracion la declaración de impuesto con los datos
     * @return XML como String
     */
    String generar(DeclaracionImpuestoJpa declaracion);
}