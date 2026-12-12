package com.homesbuilding.customersupport.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.homesbuilding.customersupport.util.Text;

import jakarta.validation.constraints.NotBlank;

/** Body of {@code PATCH /api/v1/tickets/{id}/status}. The value is parsed case-insensitively by the service. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UpdateTicketStatusRequest(

		@NotBlank(message = "status is required")
		String status) {

	public UpdateTicketStatusRequest {
		status = Text.strip(status);
	}
}
