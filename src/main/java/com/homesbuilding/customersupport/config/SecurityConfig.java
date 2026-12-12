package com.homesbuilding.customersupport.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

import com.homesbuilding.customersupport.security.JwtUserAuthenticator;
import com.homesbuilding.customersupport.security.RestAccessDeniedHandler;
import com.homesbuilding.customersupport.security.RestAuthenticationEntryPoint;

/**
 * Stateless bearer-token security. Only register/login are public; everything else needs a valid token,
 * and ticket status changes additionally need the ADMIN role (enforced again inside the service).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtDecoder jwtDecoder,
			JwtUserAuthenticator authenticator, RestAuthenticationEntryPoint entryPoint,
			RestAccessDeniedHandler accessDeniedHandler) throws Exception {

		Converter<Jwt, AbstractAuthenticationToken> jwtConverter = authenticator::authenticate;

		http
				.csrf(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
						.requestMatchers("/error").permitAll()
						.requestMatchers(HttpMethod.PATCH, "/api/v1/tickets/*/status").hasRole("ADMIN")
						.anyRequest().authenticated())
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint(entryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.oauth2ResourceServer(oauth -> oauth
						.authenticationEntryPoint(entryPoint)
						.accessDeniedHandler(accessDeniedHandler)
						.jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(jwtConverter)));

		return http.build();
	}

	/** BCrypt with a per-password random salt. Cost is configurable (tests use a low cost for speed). */
	@Bean
	public PasswordEncoder passwordEncoder(@Value("${app.security.bcrypt-strength:12}") int strength) {
		return new BCryptPasswordEncoder(strength);
	}
}
