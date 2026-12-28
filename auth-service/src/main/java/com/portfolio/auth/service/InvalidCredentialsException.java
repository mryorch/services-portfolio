package com.portfolio.auth.service;

/** Mensaje genérico a propósito: no revela si falló el usuario o la contraseña. */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Credenciales inválidas");
    }
}
