package com.magnetixdian.infrastructure.pdf;

import com.magnetixdian.infrastructure.persistence.DeclaracionImpuestoJpa;

/**
 * Interfaz común para los generadores de PDF de declaraciones de impuestos.
 */
public interface GeneradorPdfDeclaracion {

    /**
     * Genera el PDF de la declaración.
     *
     * @param declaracion la declaración de impuesto con los datos
     * @return PDF como array de bytes
     */
    byte[] generar(DeclaracionImpuestoJpa declaracion);
}