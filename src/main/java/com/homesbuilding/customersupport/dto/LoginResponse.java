package com.homesbuilding.customersupport.dto;

import java.time.Instant;

/**
 * Successful login. {@code expiresIn} is the token lifetime in seconds and {@code expiresAt} the
 * absolute expiry instant, so the mobile client can schedule a re-login before the token dies.
 */
public record LoginResponse(String accessToken, String tokenType, long expiresIn, Instant expiresAt,
		UserResponse user) {

	public static LoginResponse bearer(String accessToken, long expiresIn, Instant expiresAt, UserResponse user) {
		return new LoginResponse(accessToken, "Bearer", expiresIn, expiresAt, user);
	}
}
