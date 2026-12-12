package com.homesbuilding.customersupport.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.homesbuilding.customersupport.dto.CreateTicketRequest;
import com.homesbuilding.customersupport.dto.PageResponse;
import com.homesbuilding.customersupport.dto.TicketResponse;
import com.homesbuilding.customersupport.dto.UpdateTicketStatusRequest;
import com.homesbuilding.customersupport.security.AuthenticatedUser;
import com.homesbuilding.customersupport.service.TicketService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

	private final TicketService ticketService;

	public TicketController(TicketService ticketService) {
		this.ticketService = ticketService;
	}

	@PostMapping
	public ResponseEntity<TicketResponse> create(Authentication authentication,
			@Valid @RequestBody CreateTicketRequest request) {
		TicketResponse created = ticketService.create(AuthenticatedUser.from(authentication), request);
		return ResponseEntity.created(URI.create("/api/v1/tickets/" + created.id())).body(created);
	}

	@GetMapping
	public PageResponse<TicketResponse> list(Authentication authentication,
			@RequestParam(name = "status", required = false) String status,
			@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "size", defaultValue = "" + TicketService.DEFAULT_PAGE_SIZE) int size) {
		return ticketService.list(AuthenticatedUser.from(authentication), status, page, size);
	}

	@GetMapping("/{id}")
	public TicketResponse get(Authentication authentication, @PathVariable("id") Long id) {
		return ticketService.get(AuthenticatedUser.from(authentication), id);
	}

	@PatchMapping("/{id}/status")
	public TicketResponse updateStatus(Authentication authentication, @PathVariable("id") Long id,
			@Valid @RequestBody UpdateTicketStatusRequest request) {
		return ticketService.updateStatus(AuthenticatedUser.from(authentication), id, request.status());
	}
}
