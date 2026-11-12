package com.presupuestos.usuarios.exception;

public class EmailYaExisteException extends RuntimeException {

    public EmailYaExisteException(String email) {
        super("Ya existe un usuario registrado con el email: " + email);
    }
}
