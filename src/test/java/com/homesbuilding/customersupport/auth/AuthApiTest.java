package com.homesbuilding.customersupport.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.homesbuilding.customersupport.domain.Role;
import com.homesbuilding.customersupport.domain.User;
import com.homesbuilding.customersupport.support.ApiTestSupport;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** Registration, login, token handling and /me: successful authentication and rejected credentials/tokens. */
class AuthApiTest extends ApiTestSupport {

	// ------------------------------------------------------------ registration

	@Test
	void register_createsUserRoleAccount_andNeverReturnsPasswordData() throws Exception {
		String email = uniqueEmail("new");
		register("  Jane Doe  ", email.toUpperCase(), USER_PASSWORD)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name").value("Jane Doe"))
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.createdAt").isString())
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void register_storesPasswordAsBcryptHash_notPlainText() throws Exception {
		String email = uniqueEmail("hash");
		register("Hash Check", email, USER_PASSWORD).andExpect(status().isCreated());

		User stored = userRepository.findByEmail(email).orElseThrow();
		assertThat(stored.getPasswordHash()).startsWith("$2").isNotEqualTo(USER_PASSWORD)
				.doesNotContain(USER_PASSWORD);
	}

	@Test
	void register_neverGrantsAdmin_evenWhenClientSendsRole() throws Exception {
		String email = uniqueEmail("sneaky");
		mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(
				"{\"name\":\"Sneaky User\",\"email\":\"" + email + "\",\"password\":\"" + USER_PASSWORD
						+ "\",\"role\":\"ADMIN\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("USER"));

		assertThat(userRepository.findByEmail(email).orElseThrow().getRole()).isEqualTo(Role.USER);
	}

	@Test
	void register_duplicateEmail_returns409_caseInsensitively() throws Exception {
		String email = uniqueEmail("dup");
		register("First", email, USER_PASSWORD).andExpect(status().isCreated());

		register("Second", email.toUpperCase(), USER_PASSWORD)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"))
				.andExpect(jsonPath("$.message").isString())
				.andExpect(jsonPath("$.path").value("/api/v1/auth/register"));
	}

	@Test
	void register_invalidInput_returns400WithFieldDetails() throws Exception {
		register("", "not-an-email", "short")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.details[?(@.field=='name')]").exists())
				.andExpect(jsonPath("$.details[?(@.field=='email')]").exists())
				.andExpect(jsonPath("$.details[?(@.field=='password')]").exists());
	}

	@Test
	void register_missingFields_returns400() throws Exception {
		mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.details[?(@.field=='email')]").exists());
	}

	@Test
	void register_malformedJson_returns400() throws Exception {
		mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
	}

	@Test
	void register_passwordLongerThan72Bytes_isRejected() throws Exception {
		// 40 characters but 80 bytes in UTF-8: passes the character-length check, fails the BCrypt byte limit.
		String multiByte = "é".repeat(40);
		register("Long Password", uniqueEmail("long"), multiByte)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.details[?(@.field=='password')]").exists());
	}

	// ------------------------------------------------------------------- login

	@Test
	void login_withValidCredentials_returnsBearerTokenWithExpiry() throws Exception {
		String email = uniqueEmail("login");
		register("Login User", email, USER_PASSWORD).andExpect(status().isCreated());

		login(email, USER_PASSWORD)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isString())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.expiresIn").value(900))
				.andExpect(jsonPath("$.expiresAt").isString())
				.andExpect(jsonPath("$.user.email").value(email))
				.andExpect(jsonPath("$.user.role").value("USER"))
				.andExpect(jsonPath("$.user.passwordHash").doesNotExist());
	}

	@Test
	void login_isCaseInsensitiveForEmail() throws Exception {
		String email = uniqueEmail("case");
		register("Case User", email, USER_PASSWORD).andExpect(status().isCreated());

		login(email.toUpperCase(), USER_PASSWORD).andExpect(status().isOk());
	}

	@Test
	void login_withWrongPassword_returns401() throws Exception {
		String email = uniqueEmail("wrongpw");
		register("Wrong Pw", email, USER_PASSWORD).andExpect(status().isCreated());

		login(email, "Totally-Wrong-1")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.accessToken").doesNotExist());
	}

	@Test
	void login_withUnknownEmail_returnsSame401AsWrongPassword() throws Exception {
		login(uniqueEmail("ghost"), USER_PASSWORD)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.message").value("Invalid email or password"));
	}

	@Test
	void login_withBlankFields_returns400() throws Exception {
		login("", "")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	// -------------------------------------------------------------------- /me

	@Test
	void me_withValidToken_returnsProfileWithoutPasswordData() throws Exception {
		String email = uniqueEmail("me");
		register("Me User", email, USER_PASSWORD).andExpect(status().isCreated());
		String token = loginToken(email, USER_PASSWORD);

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.name").value("Me User"))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void me_withoutToken_returns401() throws Exception {
		mvc.perform(get("/api/v1/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
				.andExpect(jsonPath("$.message").isString())
				.andExpect(jsonPath("$.path").value("/api/v1/me"));
	}

	@Test
	void me_withGarbageToken_returns401InvalidToken() throws Exception {
		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, "Bearer this.is.not-a-jwt"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	void me_withExpiredToken_returns401TokenExpired() throws Exception {
		long userId = userIdOf(newUserToken("expired"));
		Instant now = Instant.now();
		String expired = signedToken(userId, now.minusSeconds(7200), now.minusSeconds(3600));

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(expired)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
	}

	@Test
	void me_withTokenSignedByAnotherKey_returns401() throws Exception {
		long userId = userIdOf(newUserToken("forged"));
		SecretKey otherKey = new SecretKeySpec(
				"a-completely-different-signing-key-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		JwtEncoder otherEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(otherKey));
		Instant now = Instant.now();
		String forged = signedToken(otherEncoder, jwtProperties.issuer(), userId, now, now.plusSeconds(600));

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(forged)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	void me_withTokenFromAnotherIssuer_returns401() throws Exception {
		long userId = userIdOf(newUserToken("issuer"));
		Instant now = Instant.now();
		String token = signedToken(jwtEncoder, "some-other-service", userId, now, now.plusSeconds(600));

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	void me_withTokenOfDeletedUser_returns401() throws Exception {
		String token = newUserToken("deleted");
		long userId = userIdOf(token);
		userRepository.deleteById(userId);

		mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
	}

	@Test
	void errorResponses_neverExposeStackTraces() throws Exception {
		mvc.perform(get("/api/v1/does-not-exist").header(HttpHeaders.AUTHORIZATION, bearer(newUserToken("trace"))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.trace").doesNotExist())
				.andExpect(jsonPath("$.exception").doesNotExist())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
	}
}
