package com.homesbuilding.customersupport.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.homesbuilding.customersupport.util.Text;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/v1/auth/register}. There is deliberately no {@code role} property: unknown
 * properties are ignored, so a client can never choose its own role.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RegisterRequest(

		@NotBlank(message = "name is required")
		@Size(min = 2, max = 100, message = "name must be between 2 and 100 characters")
		String name,

		@NotBlank(message = "email is required")
		@Size(max = 254, message = "email must be at most 254 characters")
		@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "email must be a valid email address")
		String email,

		@NotBlank(message = "password is required")
		@Size(min = 8, max = 72, message = "password must be between 8 and 72 characters")
		String password) {

	public RegisterRequest {
		name = Text.strip(name);
		email = Text.normaliseEmail(email);
	}
}
