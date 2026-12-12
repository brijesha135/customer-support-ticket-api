package com.homesbuilding.customersupport.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** Wires the HS256 JWT encoder/decoder from {@link JwtProperties}; refuses to start with a weak secret. */
@Configuration
@EnableConfigurationProperties({ JwtProperties.class, SeedProperties.class })
public class JwtConfig {

	static final int MIN_SECRET_BYTES = 32;

	@Bean
	public JwtEncoder jwtEncoder(JwtProperties properties) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey(properties)));
	}

	@Bean
	public JwtDecoder jwtDecoder(JwtProperties properties) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(signingKey(properties))
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		// Zero clock skew: a token is rejected the moment it expires.
		OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
				new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(properties.issuer()));
		decoder.setJwtValidator(validator);
		return decoder;
	}

	private static SecretKey signingKey(JwtProperties properties) {
		String secret = properties.secret();
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
			throw new IllegalStateException("JWT_SECRET (app.jwt.secret) must be set to at least " + MIN_SECRET_BYTES
					+ " bytes. Generate one with: openssl rand -base64 48");
		}
		if (properties.accessTokenTtl() == null || properties.accessTokenTtl().isZero()
				|| properties.accessTokenTtl().isNegative()) {
			throw new IllegalStateException("JWT_ACCESS_TOKEN_TTL (app.jwt.access-token-ttl) must be a positive duration, e.g. PT1H");
		}
		return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}
}
