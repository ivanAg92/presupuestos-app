package com.presupuestos.presupuestos.exception;

/**
 * Colision cruzada de nombres entre MetaAhorro y Presupuesto (una meta no puede llamarse
 * igual, sin distinguir mayusculas, que una categoria de presupuesto del mismo usuario,
 * y viceversa). Usada por ambos servicios, con un mensaje distinto segun el sentido.
 */
public class NombreEnConflictoException extends RuntimeException {

    public NombreEnConflictoException(String mensaje) {
        super(mensaje);
    }
}
