package com.homesbuilding.customersupport.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import com.homesbuilding.customersupport.support.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;

/** Ticket creation, listing/filtering/pagination and ownership enforcement. */
class TicketApiTest extends ApiTestSupport {

	// ---------------------------------------------------------------- create

	@Test
	void createTicket_returns201_defaultsToOpen_andBelongsToCaller() throws Exception {
		String token = newUserToken("creator");
		long userId = userIdOf(token);

		MvcResult result = postTicket(token, "  Cannot log in  ", "The login screen keeps showing a spinner.")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("Cannot log in"))
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.ownerId").value(userId))
				.andExpect(jsonPath("$.createdAt").isString())
				.andExpect(jsonPath("$.updatedAt").isString())
				.andReturn();

		Number id = JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
		assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo("/api/v1/tickets/" + id.longValue());
	}

	@Test
	void createTicket_ignoresClientSuppliedStatusAndOwner() throws Exception {
		String token = newUserToken("mass");
		long userId = userIdOf(token);

		mvc.perform(post("/api/v1/tickets")
				.header(HttpHeaders.AUTHORIZATION, bearer(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Crafted ticket\",\"description\":\"Trying to set restricted fields.\","
						+ "\"status\":\"RESOLVED\",\"ownerId\":1}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.ownerId").value(userId));
	}

	@Test
	void createTicket_validatesTitleAndDescriptionLengths() throws Exception {
		String token = newUserToken("validate");

		postTicket(token, "ab", "short")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.details[?(@.field=='title')]").exists())
				.andExpect(jsonPath("$.details[?(@.field=='description')]").exists());

		postTicket(token, "t".repeat(151), "A perfectly fine description.")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.details[?(@.field=='title')]").exists());

		postTicket(token, "Valid title", "d".repeat(2001))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.details[?(@.field=='description')]").exists());

		postTicket(token, "   ", "   ")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.details[?(@.field=='title')]").exists());
	}

	@Test
	void ticketEndpoints_withoutToken_return401() throws Exception {
		postTicket(null, "No token ticket", "This should never be created.")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
		getAs(null, "/api/v1/tickets").andExpect(status().isUnauthorized());
		getAs(null, "/api/v1/tickets/1").andExpect(status().isUnauthorized());
		patchStatus(null, 1L, "IN_PROGRESS").andExpect(status().isUnauthorized());
	}

	// ------------------------------------------------------------------ list

	@Test
	void listTickets_returnsOnlyCallersTickets_withPaginationFields() throws Exception {
		String alice = newUserToken("alice");
		String bob = newUserToken("bob");
		createTicket(alice, "Alice ticket one");
		createTicket(alice, "Alice ticket two");
		createTicket(bob, "Bob ticket one");

		getAs(alice, "/api/v1/tickets")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].title").value("Alice ticket two"))
				.andExpect(jsonPath("$.content[1].title").value("Alice ticket one"))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true))
				.andExpect(jsonPath("$.hasNext").value(false));

		getAs(bob, "/api/v1/tickets")
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].title").value("Bob ticket one"));
	}

	@Test
	void listTickets_paginates() throws Exception {
		String token = newUserToken("pager");
		for (int i = 1; i <= 3; i++) {
			createTicket(token, "Paged ticket " + i);
		}

		getAs(token, "/api/v1/tickets?page=0&size=2")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].title").value("Paged ticket 3"))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false))
				.andExpect(jsonPath("$.hasNext").value(true));

		getAs(token, "/api/v1/tickets?page=1&size=2")
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title").value("Paged ticket 1"))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true))
				.andExpect(jsonPath("$.hasNext").value(false));

		getAs(token, "/api/v1/tickets?page=5&size=2")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(0));
	}

	@Test
	void listTickets_filtersByStatus_caseInsensitively() throws Exception {
		String user = newUserToken("filter");
		String admin = adminToken();
		long open = createTicket(user, "Stays open");
		long inProgress = createTicket(user, "Gets picked up");
		patchStatus(admin, inProgress, "IN_PROGRESS").andExpect(status().isOk());

		getAs(user, "/api/v1/tickets?status=OPEN")
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(open));
		getAs(user, "/api/v1/tickets?status=in_progress")
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(inProgress));
		getAs(user, "/api/v1/tickets?status=RESOLVED")
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void listTickets_rejectsInvalidPaginationAndStatus() throws Exception {
		String token = newUserToken("badparams");

		getAs(token, "/api/v1/tickets?page=-1")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.details[?(@.field=='page')]").exists());
		getAs(token, "/api/v1/tickets?size=0")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.details[?(@.field=='size')]").exists());
		getAs(token, "/api/v1/tickets?size=101")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.details[?(@.field=='size')]").exists());
		getAs(token, "/api/v1/tickets?status=DONE")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.details[?(@.field=='status')]").exists());
		getAs(token, "/api/v1/tickets?page=abc")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.details[?(@.field=='page')]").exists());
	}

	@Test
	void listTickets_adminSeesTicketsOfEveryUser() throws Exception {
		String alice = newUserToken("adm-alice");
		String bob = newUserToken("adm-bob");
		long aliceTicket = createTicket(alice, "Admin sees Alice");
		long bobTicket = createTicket(bob, "Admin sees Bob");

		getAs(adminToken(), "/api/v1/tickets?size=100")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[?(@.id==" + aliceTicket + ")]").exists())
				.andExpect(jsonPath("$.content[?(@.id==" + bobTicket + ")]").exists());
	}

	// ------------------------------------------------------- get by id / ownership

	@Test
	void getTicket_ownerCanRead() throws Exception {
		String token = newUserToken("reader");
		long id = createTicket(token, "My own ticket");

		getAs(token, "/api/v1/tickets/" + id)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.title").value("My own ticket"));
	}

	@Test
	void getTicket_ofAnotherUser_isDenied() throws Exception {
		String owner = newUserToken("owner");
		String intruder = newUserToken("intruder");
		long id = createTicket(owner, "Private ticket");

		getAs(intruder, "/api/v1/tickets/" + id)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"))
				.andExpect(jsonPath("$.title").doesNotExist())
				.andExpect(jsonPath("$.description").doesNotExist());

		// The intruder's list must not leak it either.
		getAs(intruder, "/api/v1/tickets").andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void getTicket_adminCanReadAnyTicket() throws Exception {
		String owner = newUserToken("owned");
		long id = createTicket(owner, "Visible to admin");

		getAs(adminToken(), "/api/v1/tickets/" + id)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id));
	}

	@Test
	void getTicket_unknownId_returns404() throws Exception {
		getAs(newUserToken("missing"), "/api/v1/tickets/999999999")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
	}

	@Test
	void getTicket_nonNumericId_returns400() throws Exception {
		getAs(newUserToken("badid"), "/api/v1/tickets/abc")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void unsupportedMethod_returns405() throws Exception {
		mvc.perform(delete("/api/v1/tickets/1").header(HttpHeaders.AUTHORIZATION, bearer(newUserToken("delete"))))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}
}
