package com.homesbuilding.customersupport.support;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.homesbuilding.customersupport.config.JwtProperties;
import com.homesbuilding.customersupport.repository.UserRepository;
import com.homesbuilding.customersupport.util.Text;
import com.jayway.jsonpath.JsonPath;

/**
 * Shared helpers for the integration tests. They drive the real application (security filter chain, validation,
 * JPA, Flyway on in-memory H2) through MockMvc, using real JWTs obtained from the login endpoint.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class ApiTestSupport {

	/** Throw-away password used for users created inside tests. */
	protected static final String USER_PASSWORD = "Correct-Horse-9";

	@Autowired
	private WebApplicationContext context;

	@Autowired
	protected JwtEncoder jwtEncoder;

	@Autowired
	protected JwtProperties jwtProperties;

	@Autowired
	protected UserRepository userRepository;

	@Value("${app.seed.admin.email}")
	protected String adminEmail;

	@Value("${app.seed.admin.password}")
	protected String adminPassword;

	protected MockMvc mvc;

	@BeforeEach
	void initMockMvc() {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	// ---------------------------------------------------------------- helpers

	/** Builds a flat JSON object from alternating key/value strings; null values are omitted. */
	protected static String json(String... keyValues) {
		StringBuilder out = new StringBuilder("{");
		boolean first = true;
		for (int i = 0; i < keyValues.length; i += 2) {
			if (keyValues[i + 1] == null) {
				continue;
			}
			if (!first) {
				out.append(',');
			}
			first = false;
			out.append('"').append(Text.escapeJson(keyValues[i])).append("\":\"")
					.append(Text.escapeJson(keyValues[i + 1])).append('"');
		}
		return out.append('}').toString();
	}

	protected static String uniqueEmail(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
	}

	protected static String bearer(String token) {
		return "Bearer " + token;
	}

	protected ResultActions register(String name, String email, String password) throws Exception {
		return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(json("name", name, "email", email, "password", password)));
	}

	protected ResultActions login(String email, String password) throws Exception {
		return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json("email", email, "password", password)));
	}

	protected String loginToken(String email, String password) throws Exception {
		String body = login(email, password).andExpect(status().isOk()).andReturn().getResponse()
				.getContentAsString(StandardCharsets.UTF_8);
		return JsonPath.read(body, "$.accessToken");
	}

	/** Registers a brand-new USER and returns a valid access token for it. */
	protected String newUserToken(String prefix) throws Exception {
		String email = uniqueEmail(prefix);
		register("Test " + prefix, email, USER_PASSWORD).andExpect(status().isCreated());
		return loginToken(email, USER_PASSWORD);
	}

	protected String adminToken() throws Exception {
		return loginToken(adminEmail, adminPassword);
	}

	protected long userIdOf(String token) throws Exception {
		String body = mvc.perform(get("/api/v1/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	protected ResultActions postTicket(String token, String title, String description) throws Exception {
		MockHttpServletRequestBuilder request = post("/api/v1/tickets").contentType(MediaType.APPLICATION_JSON)
				.content(json("title", title, "description", description));
		if (token != null) {
			request.header(HttpHeaders.AUTHORIZATION, bearer(token));
		}
		return mvc.perform(request);
	}

	protected long createTicket(String token, String title) throws Exception {
		String body = postTicket(token, title, "Detailed description for " + title)
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
		return ((Number) JsonPath.read(body, "$.id")).longValue();
	}

	protected ResultActions patchStatus(String token, long ticketId, String statusValue) throws Exception {
		MockHttpServletRequestBuilder request = patch("/api/v1/tickets/" + ticketId + "/status")
				.contentType(MediaType.APPLICATION_JSON).content(json("status", statusValue));
		if (token != null) {
			request.header(HttpHeaders.AUTHORIZATION, bearer(token));
		}
		return mvc.perform(request);
	}

	protected ResultActions getAs(String token, String url) throws Exception {
		MockHttpServletRequestBuilder request = get(url);
		if (token != null) {
			request.header(HttpHeaders.AUTHORIZATION, bearer(token));
		}
		return mvc.perform(request);
	}

	/** Signs a token with the application's own key but arbitrary timestamps (for expiry tests). */
	protected String signedToken(long userId, Instant issuedAt, Instant expiresAt) {
		return signedToken(jwtEncoder, jwtProperties.issuer(), userId, issuedAt, expiresAt);
	}

	protected static String signedToken(JwtEncoder encoder, String issuer, long userId, Instant issuedAt,
			Instant expiresAt) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.subject(String.valueOf(userId))
				.issuedAt(issuedAt)
				.expiresAt(expiresAt)
				.claim("role", "USER")
				.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}
}
