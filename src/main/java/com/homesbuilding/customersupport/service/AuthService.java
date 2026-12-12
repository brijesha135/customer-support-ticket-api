package com.homesbuilding.customersupport.service;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homesbuilding.customersupport.domain.Role;
import com.homesbuilding.customersupport.domain.User;
import com.homesbuilding.customersupport.dto.LoginRequest;
import com.homesbuilding.customersupport.dto.LoginResponse;
import com.homesbuilding.customersupport.dto.RegisterRequest;
import com.homesbuilding.customersupport.dto.UserResponse;
import com.homesbuilding.customersupport.exception.ApiException;
import com.homesbuilding.customersupport.repository.UserRepository;
import com.homesbuilding.customersupport.security.IssuedToken;
import com.homesbuilding.customersupport.security.TokenService;

@Service
public class AuthService {

	/** BCrypt only uses the first 72 bytes of a password. */
	static final int MAX_PASSWORD_BYTES = 72;

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokenService;
	/** Compared against when the email is unknown, so unknown-user and wrong-password take similar time. */
	private final String timingEqualisationHash;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
		this.timingEqualisationHash = passwordEncoder.encode("timing-equalisation-placeholder-value");
	}

	/** Creates a USER account. The role is fixed here; no request field can influence it. */
	@Transactional
	public UserResponse register(RegisterRequest request) {
		if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw ApiException.validation("password", "password must be at most 72 bytes when encoded as UTF-8");
		}
		if (users.existsByEmail(request.email())) {
			throw ApiException.emailTaken();
		}
		User user = new User(request.name(), request.email(), passwordEncoder.encode(request.password()), Role.USER);
		try {
			user = users.saveAndFlush(user);
		}
		catch (DataIntegrityViolationException ex) {
			// Lost a race with a concurrent registration of the same email (unique constraint).
			throw ApiException.emailTaken();
		}
		return UserResponse.from(user);
	}

	@Transactional(readOnly = true)
	public LoginResponse login(LoginRequest request) {
		Optional<User> found = users.findByEmail(request.email());
		boolean passwordFits = request.password().getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_BYTES;
		String hash = found.map(User::getPasswordHash).orElse(timingEqualisationHash);
		boolean matches = passwordFits && passwordEncoder.matches(request.password(), hash);
		if (found.isEmpty() || !matches) {
			throw ApiException.invalidCredentials();
		}
		User user = found.get();
		IssuedToken token = tokenService.issue(user);
		return LoginResponse.bearer(token.value(), token.expiresInSeconds(), token.expiresAt(),
				UserResponse.from(user));
	}
}
