package com.homesbuilding.customersupport.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.homesbuilding.customersupport.dto.ApiError;
import com.homesbuilding.customersupport.exception.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Writes the standard JSON error for every 401. The {@code code} tells the client why:
 * {@code AUTHENTICATION_REQUIRED} (no bearer token), {@code TOKEN_EXPIRED} (re-login) or {@code INVALID_TOKEN}.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		boolean bearerPresent = header != null && header.regionMatches(true, 0, "Bearer ", 0, 7);

		ErrorCode code;
		String message;
		if (!bearerPresent) {
			code = ErrorCode.AUTHENTICATION_REQUIRED;
			message = "Authentication is required. Send 'Authorization: Bearer <accessToken>'";
		}
		else if (authException.getMessage() != null
				&& authException.getMessage().toLowerCase(Locale.ROOT).contains("expired")) {
			code = ErrorCode.TOKEN_EXPIRED;
			message = "Access token has expired. Log in again";
		}
		else {
			code = ErrorCode.INVALID_TOKEN;
			message = "Access token is invalid";
		}

		ApiError body = ApiError.of(code, message, request.getRequestURI());
		response.setStatus(code.status().value());
		response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
		response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write(body.toJson());
	}
}
