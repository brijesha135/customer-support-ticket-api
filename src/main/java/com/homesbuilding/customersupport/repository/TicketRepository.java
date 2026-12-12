package com.homesbuilding.customersupport.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.homesbuilding.customersupport.domain.Ticket;
import com.homesbuilding.customersupport.domain.TicketStatus;

/**
 * Only derived queries are used, so every value is bound as a parameter (no string-built SQL/JPQL).
 * The owner is fetched together with the ticket to avoid N+1 queries when mapping responses.
 */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

	@EntityGraph(attributePaths = "owner")
	Optional<Ticket> findWithOwnerById(Long id);

	@Override
	@EntityGraph(attributePaths = "owner")
	Page<Ticket> findAll(Pageable pageable);

	@EntityGraph(attributePaths = "owner")
	Page<Ticket> findByStatus(TicketStatus status, Pageable pageable);

	@EntityGraph(attributePaths = "owner")
	Page<Ticket> findByOwnerId(Long ownerId, Pageable pageable);

	@EntityGraph(attributePaths = "owner")
	Page<Ticket> findByOwnerIdAndStatus(Long ownerId, TicketStatus status, Pageable pageable);

	long countByOwnerId(Long ownerId);
}
