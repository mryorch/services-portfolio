package com.portfolio.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.auth.domain.User;
import com.portfolio.auth.dto.LoginRequest;
import com.portfolio.auth.dto.LoginResponse;
import com.portfolio.auth.dto.RegisterRequest;
import com.portfolio.auth.dto.UserResponse;
import com.portfolio.auth.repository.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository repository = mock(UserRepository.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // coste bajo para tests rápidos
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = newService(NOW);
        when(repository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    private AuthService newService(Instant now) {
        return new AuthService(repository, encoder, jwtService, Clock.fixed(now, ZoneOffset.UTC), MAX_ATTEMPTS, 15);
    }

    private User existingUser() {
        User user = new User("alice", encoder.encode("Secret123"), "alice@example.com");
        when(repository.findByUsername("alice")).thenReturn(Optional.of(user));
        return user;
    }

    // ---------- register ----------

    @Test
    void registerStoresHashedPasswordAndNormalizedUsername() {
        when(repository.existsByUsername("alice")).thenReturn(false);

        UserResponse response = service.register(new RegisterRequest("  Alice ", "Secret123", "alice@example.com"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(response.username()).isEqualTo("alice");
        assertThat(saved.getPasswordHash()).isNotEqualTo("Secret123");
        assertThat(encoder.matches("Secret123", saved.getPasswordHash())).isTrue();
    }

    @Test
    void registerRejectsDuplicatedUsername() {
        when(repository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("alice", "Secret123", "a@example.com")))
                .isInstanceOf(UsernameAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    // ---------- login ----------

    @Test
    void loginWithValidCredentialsReturnsToken() {
        existingUser();
        when(jwtService.generateToken("alice")).thenReturn("jwt-token");
        when(jwtService.expiresInSeconds()).thenReturn(3600L);

        LoginResponse response = service.login(new LoginRequest("ALICE", "Secret123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
    }

    @Test
    void loginWithWrongPasswordCountsFailedAttempt() {
        User user = existingUser();

        assertThatThrownBy(() -> service.login(new LoginRequest("alice", "wrong-pass1")))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(user.getFailedAttempts()).isEqualTo(1);
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void loginWithUnknownUserFailsWithSameGenericError() {
        when(repository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("ghost", "Secret123")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Credenciales inválidas");
        verify(repository, never()).save(any());
    }

    @Test
    void accountIsLockedAfterMaxFailedAttempts() {
        User user = existingUser();

        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            assertThatThrownBy(() -> service.login(new LoginRequest("alice", "wrong-pass1")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        assertThat(user.isLocked(NOW)).isTrue();
        // aunque ahora la contraseña sea correcta, la cuenta sigue bloqueada
        assertThatThrownBy(() -> service.login(new LoginRequest("alice", "Secret123")))
                .isInstanceOf(AccountLockedException.class);
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void loginSucceedsAgainOnceLockExpires() {
        User user = existingUser();
        // bloqueo que terminó hace 45 minutos
        user.registerFailure(1, Duration.ofMinutes(15), NOW.minus(Duration.ofHours(1)));
        when(jwtService.generateToken("alice")).thenReturn("jwt-token");

        LoginResponse response = service.login(new LoginRequest("alice", "Secret123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(user.getLockedUntil()).isNull();
        assertThat(user.getFailedAttempts()).isZero();
    }

    @Test
    void successfulLoginResetsFailedAttempts() {
        User user = existingUser();
        assertThatThrownBy(() -> service.login(new LoginRequest("alice", "wrong-pass1")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(user.getFailedAttempts()).isEqualTo(1);
        when(jwtService.generateToken("alice")).thenReturn("jwt-token");

        service.login(new LoginRequest("alice", "Secret123"));

        assertThat(user.getFailedAttempts()).isZero();
    }
}
