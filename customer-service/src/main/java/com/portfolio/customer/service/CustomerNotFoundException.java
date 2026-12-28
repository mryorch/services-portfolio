package com.portfolio.customer.service;

import java.util.UUID;

public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(UUID id) {
        super("Cliente no encontrado: " + id);
    }
}
