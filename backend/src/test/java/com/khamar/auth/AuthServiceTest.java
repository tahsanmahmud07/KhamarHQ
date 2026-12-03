package com.khamar.auth;

import com.khamar.domain.User;
import com.khamar.exception.InvalidInputException;
import com.khamar.exception.TooManyAttemptsException;
import com.khamar.exception.UnauthorizedException;
import com.khamar.repository.InMemoryRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant start) {
            this.instant = start;
        }

        void advance(Duration d) {
            this.instant = this.instant.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @Test
    void passwordHasherUsesRandomSaltAndVerifiesCorrectly() {
        PasswordHasher hasher = new PasswordHasher();
        String hash1 = hasher.hash("secret1234");
        String hash2 = hasher.hash("secret1234");

        assertNotEquals(hash1, hash2);
        assertTrue(hasher.verify("secret1234", hash1));
        assertTrue(hasher.verify("secret1234", hash2));
        assertFalse(hasher.verify("wrongpass", hash1));
        assertFalse(hasher.verify("secret1234", "malformed"));
    }

    @Test
    void registerLoginAndTokenExpiryWorkWithClock() {
        MutableClock clock = new MutableClock(Instant.parse("2026-06-01T10:00:00Z"));
        AuthService auth = new InMemoryAuthService(
                new InMemoryRepository<>(), new PasswordHasher(), clock, Duration.ofHours(1));

        User registered = auth.register("Rahim", "rahim@example.com", "strongPass1");
        assertEquals("rahim@example.com", registered.getEmail());

        // Short password and duplicate email rejected
        assertThrows(InvalidInputException.class, () -> auth.register("Short", "s@example.com", "1234567"));
        assertThrows(InvalidInputException.class, () -> auth.register("Dup", "RAHIM@example.com", "strongPass1"));

        String token = auth.login("rahim@example.com", "strongPass1");
        assertNotNull(token);
        assertFalse(token.isBlank());

        Optional<User> resolved = auth.userFor(token);
        assertTrue(resolved.isPresent());
        assertEquals(registered.getId(), resolved.get().getId());

        // Advance past token TTL -> token expires
        clock.advance(Duration.ofMinutes(61));
        assertTrue(auth.userFor(token).isEmpty());
    }

    @Test
    void locksOutAfterFiveFailedLoginsWithinTenMinutes() {
        MutableClock clock = new MutableClock(Instant.parse("2026-06-01T10:00:00Z"));
        AuthService auth = new InMemoryAuthService(new InMemoryRepository<>(), new PasswordHasher(), clock);
        auth.register("Karim", "karim@example.com", "correctPass1");

        for (int i = 0; i < 5; i++) {
            assertThrows(UnauthorizedException.class, () -> auth.login("karim@example.com", "wrongPass1"));
        }
        // 6th attempt within 10 minutes -> TooManyAttemptsException (HTTP 429)
        assertThrows(TooManyAttemptsException.class, () -> auth.login("karim@example.com", "correctPass1"));

        // After 10+ minutes, login succeeds again
        clock.advance(Duration.ofMinutes(11));
        String token = auth.login("karim@example.com", "correctPass1");
        assertTrue(auth.userFor(token).isPresent());
    }
}
