package com.portfolio.auth.service;

import java.time.Instant;

public class AccountLockedException extends RuntimeException {
    public AccountLockedException(Instant until) {
        super("Cuenta bloqueada temporalmente hasta " + until);
    }
}
