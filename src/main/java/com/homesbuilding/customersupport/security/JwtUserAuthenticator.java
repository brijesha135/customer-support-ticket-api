package com.homesbuilding.customersupport.security;

import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import com.homesbuilding.customersupport.domain.User;
import com.homesbuilding.customersupport.repository.UserRepository;

/**
 * Turns a cryptographically valid JWT into an authenticated principal. The account is reloaded from the
 * database so deleted users are rejected and the <em>current</em> role (not the one in the token) decides access.
 */
@Component
public class JwtUserAuthenticator {

	private final UserRepository users;

	public JwtUserAuthenticator(UserRepository users) {
		this.users = users;
	}

	public UsernamePasswordAuthenticationToken authenticate(Jwt jwt) {
		long userId;
		try {
			userId = Long.parseLong(jwt.getSubject());
		}
		catch (NumberFormatException ex) {
			throw new InvalidBearerTokenException("Token subject is not a valid user id");
		}
		User user = users.findById(userId)
				.orElseThrow(() -> new InvalidBearerTokenException("Token subject no longer exists"));
		AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole());
		List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
		return new UsernamePasswordAuthenticationToken(principal, jwt, authorities);
	}
}
