package com.homesbuilding.customersupport.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Seed-data settings ({@code app.seed.*}); every value comes from environment variables. */
@ConfigurationProperties(prefix = "app.seed")
public record SeedProperties(@DefaultValue Admin admin, @DefaultValue Demo demo) {

	public record Admin(@DefaultValue("Support Admin") String name, String email, String password) {

		public boolean configured() {
			return email != null && !email.isBlank() && password != null && !password.isBlank();
		}
	}

	public record Demo(boolean enabled, String password) {
	}
}
