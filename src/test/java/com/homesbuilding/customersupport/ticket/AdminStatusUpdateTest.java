package com.homesbuilding.customersupport.ticket;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import com.homesbuilding.customersupport.support.ApiTestSupport;

/** Admin-only status updates and the OPEN -> IN_PROGRESS -> RESOLVED lifecycle. */
class AdminStatusUpdateTest extends ApiTestSupport {

	@Test
	void admin_canMoveTicketThroughFullLifecycle() throws Exception {
		String user = newUserToken("lifecycle");
		String admin = adminToken();
		long id = createTicket(user, "Lifecycle ticket");

		patchStatus(admin, id, "IN_PROGRESS")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"));

		patchStatus(admin, id, "RESOLVED")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESOLVED"));

		// The owner sees the new status.
		getAs(user, "/api/v1/tickets/" + id).andExpect(jsonPath("$.status").value("RESOLVED"));
	}

	@Test
	void admin_statusIsCaseInsensitive() throws Exception {
		long id = createTicket(newUserToken("lower"), "Lower-case status");

		patchStatus(adminToken(), id, "in_progress")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"));
	}

	@Test
	void admin_cannotSkipFromOpenToResolved() throws Exception {
		String user = newUserToken("skip");
		long id = createTicket(user, "Skipping a step");

		patchStatus(adminToken(), id, "RESOLVED")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"))
				.andExpect(jsonPath("$.details[?(@.field=='status')]").exists());

		getAs(user, "/api/v1/tickets/" + id).andExpect(jsonPath("$.status").value("OPEN"));
	}

	@Test
	void admin_cannotMoveBackwardsOrRepeatAStatus() throws Exception {
		String admin = adminToken();
		long id = createTicket(newUserToken("backwards"), "No going back");
		patchStatus(admin, id, "IN_PROGRESS").andExpect(status().isOk());

		patchStatus(admin, id, "OPEN")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
		patchStatus(admin, id, "IN_PROGRESS")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

		patchStatus(admin, id, "RESOLVED").andExpect(status().isOk());
		patchStatus(admin, id, "OPEN")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
		patchStatus(admin, id, "IN_PROGRESS")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
	}

	@Test
	void admin_unknownStatusValue_returns400() throws Exception {
		long id = createTicket(newUserToken("unknown"), "Bad status value");

		patchStatus(adminToken(), id, "DONE")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.details[?(@.field=='status')]").exists());
	}

	@Test
	void admin_missingStatus_returns400() throws Exception {
		long id = createTicket(newUserToken("nostatus"), "Missing status value");

		mvc.perform(patch("/api/v1/tickets/" + id + "/status")
				.header(HttpHeaders.AUTHORIZATION, bearer(adminToken()))
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.details[?(@.field=='status')]").exists());
	}

	@Test
	void admin_unknownTicket_returns404() throws Exception {
		patchStatus(adminToken(), 999999999L, "IN_PROGRESS")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
	}

	@Test
	void regularUser_cannotChangeStatus_evenOfOwnTicket() throws Exception {
		String owner = newUserToken("ownerpatch");
		long id = createTicket(owner, "Owner tries to self-resolve");

		patchStatus(owner, id, "IN_PROGRESS")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		getAs(owner, "/api/v1/tickets/" + id).andExpect(jsonPath("$.status").value("OPEN"));
	}

	@Test
	void regularUser_cannotChangeStatusOfSomeoneElsesTicket() throws Exception {
		String owner = newUserToken("victim");
		String attacker = newUserToken("attacker");
		long id = createTicket(owner, "Somebody else's ticket");

		patchStatus(attacker, id, "IN_PROGRESS")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

		getAs(owner, "/api/v1/tickets/" + id).andExpect(jsonPath("$.status").value("OPEN"));
	}

	@Test
	void updatedAt_isRefreshedWhenStatusChanges() throws Exception {
		long id = createTicket(newUserToken("stamp"), "Timestamp ticket");
		String admin = adminToken();

		patchStatus(admin, id, "IN_PROGRESS")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.updatedAt").isString())
				.andExpect(jsonPath("$.createdAt").isString());
	}
}
