package com.portfolio.customer.service;

public class EmailAlreadyExistsException extends RuntimeException {
    public EmailAlreadyExistsException(String email) {
        super("Ya existe un cliente con el email: " + email);
    }
}
