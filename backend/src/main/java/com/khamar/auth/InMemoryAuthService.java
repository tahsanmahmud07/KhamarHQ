package com.khamar.auth;

import com.khamar.domain.User;
import com.khamar.exception.InvalidInputException;
import com.khamar.exception.TooManyAttemptsException;
import com.khamar.exception.UnauthorizedException;
import com.khamar.i18n.MessageKeys;
import com.khamar.repository.Repository;
import com.khamar.util.Validation;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory token-based {@link AuthService} backed by {@code Repository<User>} and {@link PasswordHasher}.
 * <p>
 * <strong>Security note:</strong> This is a basic implementation designed for the university lab and early demo;
 * tokens are stored only in memory (lost on process restart) and failed-login tracking is per-instance.
 * Replace or harden this (persistent session store or signed JWTs, distributed rate limiting, account recovery)
 * before real public deployment.
 */
public final class InMemoryAuthService implements AuthService {

    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration FAILED_WINDOW = Duration.ofMinutes(10);
    public static final Duration DEFAULT_TOKEN_TTL = Duration.ofHours(24);

    private record TokenSession(String userId, Instant expiresAt) {
    }

    private final Repository<User> users;
    private final PasswordHasher hasher;
    private final Clock clock;
    private final Duration tokenTtl;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, TokenSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> failedLogins = new ConcurrentHashMap<>();

    public InMemoryAuthService(Repository<User> users, PasswordHasher hasher, Clock clock) {
        this(users, hasher, clock, DEFAULT_TOKEN_TTL);
    }

    public InMemoryAuthService(Repository<User> users, PasswordHasher hasher, Clock clock, Duration tokenTtl) {
        this.users = Objects.requireNonNull(users, "users");
        this.hasher = Objects.requireNonNull(hasher, "hasher");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.tokenTtl = Objects.requireNonNull(tokenTtl, "tokenTtl");
    }

    @Override
    public synchronized User register(String name, String email, String password) {
        Validation.requireNonBlank(name, "name");
        String normalizedEmail = Validation.requireNonBlank(email, "email").toLowerCase(Locale.ROOT);
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new InvalidInputException(MessageKeys.ERROR_PASSWORD_SHORT);
        }
        boolean exists = users.findAll().stream()
                .anyMatch(u -> u.getEmail().equalsIgnoreCase(normalizedEmail));
        if (exists) {
            throw new InvalidInputException(MessageKeys.ERROR_EMAIL_TAKEN);
        }
        User user = new User(name, normalizedEmail, hasher.hash(password));
        users.save(user);
        return user;
    }

    @Override
    public String login(String email, String password) {
        String normalizedEmail = Validation.requireNonBlank(email, "email").toLowerCase(Locale.ROOT);
        Validation.requireNonNull(password, "password");

        if (isRateLimited(normalizedEmail)) {
            throw new TooManyAttemptsException(MessageKeys.ERROR_TOO_MANY_ATTEMPTS);
        }

        Optional<User> userOpt = users.findAll().stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(normalizedEmail))
                .findFirst();

        if (userOpt.isEmpty() || !hasher.verify(password, userOpt.get().getPasswordHash())) {
            recordFailure(normalizedEmail);
            throw new UnauthorizedException(MessageKeys.ERROR_INVALID_CREDENTIALS);
        }

        failedLogins.remove(normalizedEmail);
        String token = generateToken();
        sessions.put(token, new TokenSession(userOpt.get().getId(), clock.instant().plus(tokenTtl)));
        return token;
    }

    @Override
    public Optional<User> userFor(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        TokenSession session = sessions.get(token.trim());
        if (session == null) {
            return Optional.empty();
        }
        if (clock.instant().isAfter(session.expiresAt())) {
            sessions.remove(token.trim());
            return Optional.empty();
        }
        return users.findById(session.userId());
    }

    private boolean isRateLimited(String email) {
        Deque<Instant> attempts = failedLogins.get(email);
        if (attempts == null) {
            return false;
        }
        synchronized (attempts) {
            pruneOld(attempts);
            return attempts.size() >= MAX_FAILED_ATTEMPTS;
        }
    }

    private void recordFailure(String email) {
        Deque<Instant> attempts = failedLogins.computeIfAbsent(email, k -> new ArrayDeque<>());
        synchronized (attempts) {
            pruneOld(attempts);
            attempts.addLast(clock.instant());
        }
    }

    private void pruneOld(Deque<Instant> attempts) {
        Instant cutoff = clock.instant().minus(FAILED_WINDOW);
        while (!attempts.isEmpty() && !attempts.peekFirst().isAfter(cutoff)) {
            attempts.pollFirst();
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
