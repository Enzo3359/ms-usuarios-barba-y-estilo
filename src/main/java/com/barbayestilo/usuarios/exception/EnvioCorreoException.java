package com.barbayestilo.usuarios.exception;

public class EnvioCorreoException extends RuntimeException {
    public EnvioCorreoException(String mensaje) {
        super(mensaje);
    }
}
