package com.homesbuilding.customersupport.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.homesbuilding.customersupport.util.Text;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LoginRequest(

		@NotBlank(message = "email is required")
		@Size(max = 254, message = "email must be at most 254 characters")
		String email,

		@NotBlank(message = "password is required")
		@Size(max = 128, message = "password must be at most 128 characters")
		String password) {

	public LoginRequest {
		email = Text.normaliseEmail(email);
	}
}
