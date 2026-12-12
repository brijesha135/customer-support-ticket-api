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
import com.homesbuilding.customersupport.domain.Ticket;
import com.homesbuilding.customersupport.domain.TicketStatus;
import com.homesbuilding.customersupport.domain.User;
import com.homesbuilding.customersupport.repository.TicketRepository;
import com.homesbuilding.customersupport.repository.UserRepository;

/**
 * Optional sample data for manual testing: two regular users with a few tickets each (the administrator comes
 * from {@link AdminSeeder}). Enabled with {@code SEED_DEMO_ENABLED=true} and {@code SEED_DEMO_PASSWORD}.
 */
@Component
@Order(2)
public class DemoDataSeeder implements ApplicationRunner {

	public static final String ALICE_EMAIL = "alice.demo@example.com";
	public static final String BOB_EMAIL = "bob.demo@example.com";

	static final int MIN_PASSWORD_LENGTH = 8;

	private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

	private final SeedProperties properties;
	private final UserRepository users;
	private final TicketRepository tickets;
	private final PasswordEncoder passwordEncoder;

	public DemoDataSeeder(SeedProperties properties, UserRepository users, TicketRepository tickets,
			PasswordEncoder passwordEncoder) {
		this.properties = properties;
		this.users = users;
		this.tickets = tickets;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(ApplicationArguments args) {
		seed();
	}

	/** @return number of users created (0 when disabled or already seeded). */
	public int seed() {
		SeedProperties.Demo demo = properties.demo();
		if (!demo.enabled()) {
			return 0;
		}
		if (demo.password() == null || demo.password().length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalStateException(
					"SEED_DEMO_PASSWORD must be set to at least " + MIN_PASSWORD_LENGTH + " characters when SEED_DEMO_ENABLED=true");
		}
		int created = 0;
		created += seedUser("Alice Demo", ALICE_EMAIL, demo.password(),
				new String[][] {
						{ "App crashes when opening settings", "The app closes immediately after tapping the settings icon on the home screen." },
						{ "Cannot update billing address", "Saving a new billing address shows a spinner that never finishes." } },
				TicketStatus.OPEN);
		created += seedUser("Bob Demo", BOB_EMAIL, demo.password(),
				new String[][] {
						{ "Push notifications not arriving", "I stopped receiving push notifications after the latest update." } },
				TicketStatus.OPEN);
		if (created > 0) {
			log.info("Seeded {} demo user(s) with sample tickets", created);
		}
		return created;
	}

	private int seedUser(String name, String email, String password, String[][] sampleTickets, TicketStatus status) {
		if (users.existsByEmail(email)) {
			return 0;
		}
		User user = users.save(new User(name, email, passwordEncoder.encode(password), Role.USER));
		for (String[] sample : sampleTickets) {
			Ticket ticket = new Ticket(user, sample[0], sample[1]);
			ticket.setStatus(status);
			tickets.save(ticket);
		}
		return 1;
	}
}
