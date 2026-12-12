package com.homesbuilding.customersupport.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * JWT settings ({@code app.jwt.*}). The secret comes from the {@code JWT_SECRET} environment variable.
 *
 * @param secret          HMAC signing secret, at least 32 bytes
 * @param issuer          value of the {@code iss} claim; tokens from another issuer are rejected
 * @param accessTokenTtl  lifetime of an access token (ISO-8601 duration, e.g. PT1H)
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
		String secret,
		@DefaultValue("customer-support-api") String issuer,
		@DefaultValue("PT1H") Duration accessTokenTtl) {
}
