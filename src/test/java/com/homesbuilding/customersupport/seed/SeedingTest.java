package com.homesbuilding.customersupport.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.homesbuilding.customersupport.domain.Role;
import com.homesbuilding.customersupport.domain.User;
import com.homesbuilding.customersupport.support.ApiTestSupport;

/** The seeded administrator is the only route to ADMIN privileges. */
class SeedingTest extends ApiTestSupport {

	@Autowired
	private AdminSeeder adminSeeder;

	@Autowired
	private DemoDataSeeder demoDataSeeder;

	@Test
	void seededAdmin_existsWithHashedPassword() {
		User admin = userRepository.findByEmail(adminEmail).orElseThrow();

		assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
		assertThat(admin.getPasswordHash()).startsWith("$2").isNotEqualTo(adminPassword);
	}

	@Test
	void seededAdmin_canLoginAndIsReportedAsAdmin() throws Exception {
		login(adminEmail, adminPassword)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.role").value("ADMIN"));
	}

	@Test
	void adminSeeder_isIdempotent() {
		long before = userRepository.count();

		assertThat(adminSeeder.seed()).isFalse();
		assertThat(adminSeeder.seed()).isFalse();

		assertThat(userRepository.count()).isEqualTo(before);
	}

	@Test
	void publicRegistration_cannotTakeOverTheAdminEmail() throws Exception {
		register("Impostor", adminEmail, USER_PASSWORD)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
	}

	@Test
	void demoSeeder_doesNothingWhenDisabled() {
		long before = userRepository.count();

		assertThat(demoDataSeeder.seed()).isZero();

		assertThat(userRepository.count()).isEqualTo(before);
	}
}
