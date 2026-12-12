package com.homesbuilding.customersupport.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.homesbuilding.customersupport.dto.ApiError;
import com.homesbuilding.customersupport.dto.FieldIssue;
import com.homesbuilding.customersupport.exception.ErrorCode;

/** The security filters build error bodies by hand, so make sure the JSON is well formed and escaped. */
class ApiErrorJsonTest {

	@Test
	void toJson_containsAllContractFields() {
		String json = ApiError.of(ErrorCode.INVALID_TOKEN, "Access token is invalid", "/api/v1/me").toJson();

		assertThat(json).contains("\"status\":401").contains("\"code\":\"INVALID_TOKEN\"")
				.contains("\"message\":\"Access token is invalid\"").contains("\"path\":\"/api/v1/me\"")
				.contains("\"details\":[]").contains("\"timestamp\":\"");
	}

	@Test
	void toJson_escapesQuotesBackslashesAndControlCharacters() {
		String json = ApiError.of(ErrorCode.VALIDATION_ERROR, "say \"hi\" \\ now\nplease", "/p\"ath",
				List.of(new FieldIssue("f\"ield", "m\tessage"))).toJson();

		assertThat(json).contains("say \\\"hi\\\" \\\\ now\\nplease").contains("/p\\\"ath")
				.contains("\"field\":\"f\\\"ield\"").contains("m\\tessage");
		assertThat(json).doesNotContain("\n").doesNotContain("\t");
	}
}
