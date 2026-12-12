package com.homesbuilding.customersupport.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homesbuilding.customersupport.domain.Ticket;
import com.homesbuilding.customersupport.domain.TicketStatus;
import com.homesbuilding.customersupport.domain.User;
import com.homesbuilding.customersupport.dto.CreateTicketRequest;
import com.homesbuilding.customersupport.dto.FieldIssue;
import com.homesbuilding.customersupport.dto.PageResponse;
import com.homesbuilding.customersupport.dto.TicketResponse;
import com.homesbuilding.customersupport.exception.ApiException;
import com.homesbuilding.customersupport.repository.TicketRepository;
import com.homesbuilding.customersupport.repository.UserRepository;
import com.homesbuilding.customersupport.security.AuthenticatedUser;

@Service
public class TicketService {

	public static final int DEFAULT_PAGE_SIZE = 20;
	public static final int MAX_PAGE_SIZE = 100;

	/** Newest first; id breaks ties so paging is stable. */
	private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

	private final TicketRepository tickets;
	private final UserRepository users;

	public TicketService(TicketRepository tickets, UserRepository users) {
		this.tickets = tickets;
		this.users = users;
	}

	@Transactional
	public TicketResponse create(AuthenticatedUser actor, CreateTicketRequest request) {
		User owner = users.findById(actor.id()).orElseThrow(ApiException::invalidToken);
		Ticket saved = tickets.saveAndFlush(new Ticket(owner, request.title(), request.description()));
		return TicketResponse.from(saved);
	}

	/**
	 * Regular users see only their own tickets; admins see everyone's. Optional {@code statusFilter}
	 * is parsed case-insensitively. Page is zero-based; size must be 1..{@value #MAX_PAGE_SIZE}.
	 */
	@Transactional(readOnly = true)
	public PageResponse<TicketResponse> list(AuthenticatedUser actor, String statusFilter, int page, int size) {
		List<FieldIssue> issues = new ArrayList<>();
		if (page < 0) {
			issues.add(new FieldIssue("page", "page must be 0 or greater"));
		}
		if (size < 1 || size > MAX_PAGE_SIZE) {
			issues.add(new FieldIssue("size", "size must be between 1 and " + MAX_PAGE_SIZE));
		}
		TicketStatus status = null;
		if (statusFilter != null && !statusFilter.isBlank()) {
			status = TicketStatus.parse(statusFilter).orElse(null);
			if (status == null) {
				issues.add(new FieldIssue("status", "status must be one of " + TicketStatus.allowedValues()));
			}
		}
		if (!issues.isEmpty()) {
			throw ApiException.validation(issues);
		}

		Pageable pageable = PageRequest.of(page, size, NEWEST_FIRST);
		Page<Ticket> result;
		if (actor.isAdmin()) {
			result = status == null ? tickets.findAll(pageable) : tickets.findByStatus(status, pageable);
		}
		else {
			result = status == null ? tickets.findByOwnerId(actor.id(), pageable)
					: tickets.findByOwnerIdAndStatus(actor.id(), status, pageable);
		}
		return PageResponse.from(result.map(TicketResponse::from));
	}

	/**
	 * Owners and admins may read a ticket. Anyone else gets the same 404 as for a missing ticket, so ticket ids
	 * cannot be probed to discover which ones exist.
	 */
	@Transactional(readOnly = true)
	public TicketResponse get(AuthenticatedUser actor, Long id) {
		Ticket ticket = tickets.findWithOwnerById(id).orElseThrow(() -> ApiException.ticketNotFound(id));
		if (!actor.isAdmin() && !ticket.isOwnedBy(actor.id())) {
			throw ApiException.ticketNotFound(id);
		}
		return TicketResponse.from(ticket);
	}

	/** Admin only. Allowed transitions: OPEN -> IN_PROGRESS -> RESOLVED. */
	@Transactional
	public TicketResponse updateStatus(AuthenticatedUser actor, Long id, String requestedStatus) {
		if (!actor.isAdmin()) {
			throw ApiException.forbidden("Only administrators can change a ticket's status");
		}
		TicketStatus target = TicketStatus.parse(requestedStatus)
				.orElseThrow(() -> ApiException.validation("status",
						"status must be one of " + TicketStatus.allowedValues()));
		Ticket ticket = tickets.findWithOwnerById(id).orElseThrow(() -> ApiException.ticketNotFound(id));
		TicketStatus current = ticket.getStatus();
		if (!current.canTransitionTo(target)) {
			throw ApiException.invalidTransition(current, target);
		}
		ticket.setStatus(target);
		return TicketResponse.from(tickets.saveAndFlush(ticket));
	}
}
