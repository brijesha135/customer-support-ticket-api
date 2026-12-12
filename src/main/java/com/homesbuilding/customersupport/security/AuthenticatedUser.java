package com.homesbuilding.customersupport.security;

import org.springframework.security.core.Authentication;

import com.homesbuilding.customersupport.domain.Role;
import com.homesbuilding.customersupport.exception.ApiException;
import com.homesbuilding.customersupport.exception.ErrorCode;

/** The authenticated caller, resolved from the database on every request (never trusted from the token alone). */
public record AuthenticatedUser(Long id, String email, Role role) {

	public boolean isAdmin() {
		return role == Role.ADMIN;
	}

	/** Extracts the caller from the Spring Security context; fails with 401 if there is none. */
	public static AuthenticatedUser from(Authentication authentication) {
		if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
			return user;
		}
		throw new ApiException(ErrorCode.AUTHENTICATION_REQUIRED, "Authentication is required to access this resource");
	}
}
