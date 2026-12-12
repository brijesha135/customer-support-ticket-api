package com.homesbuilding.customersupport.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.homesbuilding.customersupport.config.SeedProperties;
import com.homesbuilding.customersupport.domain.Role;
import com.homesbuilding.customersupport.domain.User;
import com.homesbuilding.customersupport.repository.UserRepository;
import com.homesbuilding.customersupport.util.Text;

/**
 * The only way to obtain an ADMIN account. Runs at startup and creates the administrator described by
 * {@code SEED_ADMIN_EMAIL} / {@code SEED_ADMIN_PASSWORD} (+ optional {@code SEED_ADMIN_NAME}). It is idempotent
 * and does nothing when those variables are not set. The password is hashed and never logged.
 */
@Component
@Order(1)
public class AdminSeeder implements ApplicationRunner {

	static final int MIN_PASSWORD_LENGTH = 12;

	private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

	private final SeedProperties properties;
	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;

	public AdminSeeder(SeedProperties properties, UserRepository users, PasswordEncoder passwordEncoder) {
		this.properties = properties;
		this.users = users;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(ApplicationArguments args) {
		seed();
	}

	/** @return true if an admin account was created or promoted, false if nothing changed. */
	public boolean seed() {
		SeedProperties.Admin admin = properties.admin();
		if (!admin.configured()) {
			log.info("No SEED_ADMIN_EMAIL / SEED_ADMIN_PASSWORD configured; skipping admin seed");
			return false;
		}
		if (admin.password().length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalStateException(
					"SEED_ADMIN_PASSWORD must be at least " + MIN_PASSWORD_LENGTH + " characters");
		}
		String email = Text.normaliseEmail(admin.email());
		User existing = users.findByEmail(email).orElse(null);
		if (existing == null) {
			String name = admin.name() == null || admin.name().isBlank() ? "Support Admin" : admin.name().strip();
			users.save(new User(name, email, passwordEncoder.encode(admin.password()), Role.ADMIN));
			log.info("Seeded administrator account {}", email);
			return true;
		}
		if (existing.getRole() != Role.ADMIN) {
			existing.setRole(Role.ADMIN);
			users.save(existing);
			log.warn("Existing account {} was promoted to ADMIN by the startup seed configuration", email);
			return true;
		}
		return false;
	}
}
