package com.homesbuilding.customersupport.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ticket lifecycle: {@code OPEN -> IN_PROGRESS -> RESOLVED}. Only forward, single-step transitions
 * are allowed; {@code RESOLVED} is terminal.
 */
public enum TicketStatus {
	OPEN,
	IN_PROGRESS,
	RESOLVED;

	/** Statuses this status may move to. */
	public Set<TicketStatus> allowedNext() {
		return switch (this) {
			case OPEN -> Set.of(IN_PROGRESS);
			case IN_PROGRESS -> Set.of(RESOLVED);
			case RESOLVED -> Set.of();
		};
	}

	public boolean canTransitionTo(TicketStatus target) {
		return target != null && allowedNext().contains(target);
	}

	/** Case-insensitive parse; empty when the text is null or not a known status. */
	public static Optional<TicketStatus> parse(String raw) {
		if (raw == null) {
			return Optional.empty();
		}
		String normalised = raw.strip().toUpperCase(Locale.ROOT);
		return Arrays.stream(values()).filter(s -> s.name().equals(normalised)).findFirst();
	}

	/** Human-readable list of every status, e.g. {@code OPEN, IN_PROGRESS, RESOLVED}. */
	public static String allowedValues() {
		return Arrays.stream(values()).map(Enum::name).collect(Collectors.joining(", "));
	}
}
