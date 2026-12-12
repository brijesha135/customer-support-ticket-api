package com.homesbuilding.customersupport.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TicketStatusTest {

	@Test
	void openMayOnlyMoveToInProgress() {
		assertThat(TicketStatus.OPEN.canTransitionTo(TicketStatus.IN_PROGRESS)).isTrue();
		assertThat(TicketStatus.OPEN.canTransitionTo(TicketStatus.RESOLVED)).isFalse();
		assertThat(TicketStatus.OPEN.canTransitionTo(TicketStatus.OPEN)).isFalse();
	}

	@Test
	void inProgressMayOnlyMoveToResolved() {
		assertThat(TicketStatus.IN_PROGRESS.canTransitionTo(TicketStatus.RESOLVED)).isTrue();
		assertThat(TicketStatus.IN_PROGRESS.canTransitionTo(TicketStatus.OPEN)).isFalse();
		assertThat(TicketStatus.IN_PROGRESS.canTransitionTo(TicketStatus.IN_PROGRESS)).isFalse();
	}

	@Test
	void resolvedIsFinal() {
		for (TicketStatus target : TicketStatus.values()) {
			assertThat(TicketStatus.RESOLVED.canTransitionTo(target)).isFalse();
		}
		assertThat(TicketStatus.RESOLVED.allowedNext()).isEmpty();
	}

	@Test
	void nullTargetIsNeverAllowed() {
		assertThat(TicketStatus.OPEN.canTransitionTo(null)).isFalse();
	}

	@Test
	void parseIsCaseInsensitiveAndTrimsWhitespace() {
		assertThat(TicketStatus.parse(" in_progress ")).contains(TicketStatus.IN_PROGRESS);
		assertThat(TicketStatus.parse("open")).contains(TicketStatus.OPEN);
		assertThat(TicketStatus.parse("DONE")).isEmpty();
		assertThat(TicketStatus.parse(null)).isEmpty();
		assertThat(TicketStatus.parse("")).isEmpty();
	}
}
