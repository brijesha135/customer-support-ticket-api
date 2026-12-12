package com.homesbuilding.customersupport.security;

import java.time.Instant;

/** A freshly signed access token together with its lifetime. */
public record IssuedToken(String value, Instant expiresAt, long expiresInSeconds) {
}
