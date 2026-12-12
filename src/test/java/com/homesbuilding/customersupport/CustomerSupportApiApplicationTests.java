package com.homesbuilding.customersupport;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class CustomerSupportApiApplicationTests {

	@Test
	void contextLoads() {
		// Boots the full context: security, JPA, Flyway migrations and seeders.
	}

}
