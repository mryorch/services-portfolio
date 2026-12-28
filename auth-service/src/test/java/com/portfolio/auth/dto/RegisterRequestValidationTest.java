package com.portfolio.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RegisterRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validRequestHasNoViolations() {
        assertThat(validator.validate(new RegisterRequest("alice_01", "Secret123", "alice@example.com"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"short1", "onlyletters", "12345678", ""})
    void weakPasswordsAreRejected(String password) {
        assertThat(validator.validate(new RegisterRequest("alice", password, "alice@example.com"))).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "has space", "bad/char", ""})
    void invalidUsernamesAreRejected(String username) {
        assertThat(validator.validate(new RegisterRequest(username, "Secret123", "alice@example.com"))).isNotEmpty();
    }

    @Test
    void invalidEmailIsRejected() {
        assertThat(validator.validate(new RegisterRequest("alice", "Secret123", "not-an-email"))).isNotEmpty();
    }
}
