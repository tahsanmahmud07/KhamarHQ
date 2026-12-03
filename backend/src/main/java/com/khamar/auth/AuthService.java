package com.khamar.auth;

import com.khamar.domain.User;

import java.util.Optional;

/**
 * Authentication abstraction for registering users, logging in with an opaque bearer token,
 * and resolving a user from a token.
 */
public interface AuthService {

    /**
     * Creates a new user account. Passwords must be at least 8 characters and e-mails must be unique.
     *
     * @return the newly registered user
     */
    User register(String name, String email, String password);

    /**
     * Authenticates a user and returns a new opaque bearer token.
     *
     * @throws com.khamar.exception.UnauthorizedException    if credentials are invalid
     * @throws com.khamar.exception.TooManyAttemptsException if too many failed logins occurred recently
     */
    String login(String email, String password);

    /**
     * Resolves the authenticated user for a bearer token, or {@link Optional#empty()} if unknown or expired.
     */
    Optional<User> userFor(String token);
}
