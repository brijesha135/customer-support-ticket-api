package com.homesbuilding.customersupport.dto;

import java.time.Instant;

import com.homesbuilding.customersupport.domain.Ticket;
import com.homesbuilding.customersupport.domain.TicketStatus;

public record TicketResponse(Long id, String title, String description, TicketStatus status, Long ownerId,
		String ownerName, Instant createdAt, Instant updatedAt) {

	public static TicketResponse from(Ticket ticket) {
		return new TicketResponse(ticket.getId(), ticket.getTitle(), ticket.getDescription(), ticket.getStatus(),
				ticket.getOwner().getId(), ticket.getOwner().getName(), ticket.getCreatedAt(),
				ticket.getUpdatedAt());
	}
}
