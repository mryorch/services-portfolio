package com.portfolio.auth.service;

import com.portfolio.auth.domain.User;
import com.portfolio.auth.dto.LoginRequest;
import com.portfolio.auth.dto.LoginResponse;
import com.portfolio.auth.dto.RegisterRequest;
import com.portfolio.auth.dto.UserResponse;
import com.portfolio.auth.repository.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final int maxFailedAttempts;
    private final Duration lockDuration;
    /** Hash de relleno: se compara igualmente cuando el usuario no existe para igualar tiempos de respuesta. */
    private final String dummyHash;

    public AuthService(UserRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       Clock clock,
                       @Value("${auth.max-failed-attempts}") int maxFailedAttempts,
                       @Value("${auth.lock-minutes}") long lockMinutes) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String username = normalize(request.username());
        if (repository.existsByUsername(username)) {
            throw new UsernameAlreadyExistsException(username);
        }
        User user = new User(username, passwordEncoder.encode(request.password()), request.email());
        return UserResponse.from(repository.save(user));
    }

    /**
     * noRollbackFor: el contador de intentos fallidos debe persistirse aunque se lance la excepción.
     */
    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public LoginResponse login(LoginRequest request) {
        Instant now = clock.instant();
        User user = repository.findByUsername(normalize(request.username())).orElse(null);

        if (user == null) {
            passwordEncoder.matches(request.password(), dummyHash);
            throw new InvalidCredentialsException();
        }
        if (user.isLocked(now)) {
            throw new AccountLockedException(user.getLockedUntil());
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.registerFailure(maxFailedAttempts, lockDuration, now);
            repository.save(user);
            throw new InvalidCredentialsException();
        }

        user.registerSuccess();
        repository.save(user);
        return new LoginResponse(jwtService.generateToken(user.getUsername()), "Bearer",
                jwtService.expiresInSeconds());
    }

    private static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
