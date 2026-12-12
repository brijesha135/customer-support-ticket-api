package com.homesbuilding.customersupport.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.homesbuilding.customersupport.util.Text;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of {@code POST /api/v1/tickets}. Status and owner are never accepted from the client. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateTicketRequest(

		@NotBlank(message = "title is required")
		@Size(min = 3, max = 150, message = "title must be between 3 and 150 characters")
		String title,

		@NotBlank(message = "description is required")
		@Size(min = 10, max = 2000, message = "description must be between 10 and 2000 characters")
		String description) {

	public CreateTicketRequest {
		title = Text.strip(title);
		description = Text.strip(description);
	}
}
