package com.homesbuilding.customersupport.dto;

import java.time.Instant;
import java.util.List;

import com.homesbuilding.customersupport.exception.ErrorCode;
import com.homesbuilding.customersupport.util.Text;

/**
 * The single error body returned by every failing request.
 *
 * <pre>
 * { "timestamp": "...", "status": 409, "code": "EMAIL_ALREADY_EXISTS",
 *   "message": "...", "path": "/api/v1/auth/register", "details": [ { "field": "...", "message": "..." } ] }
 * </pre>
 *
 * {@code code} is the stable, machine-readable value clients should switch on.
 */
public record ApiError(Instant timestamp, int status, String code, String message, String path,
		List<FieldIssue> details) {

	public static ApiError of(ErrorCode code, String message, String path, List<FieldIssue> details) {
		return new ApiError(Instant.now(), code.status().value(), code.name(), message, path,
				details == null ? List.of() : List.copyOf(details));
	}

	public static ApiError of(ErrorCode code, String message, String path) {
		return of(code, message, path, List.of());
	}

	/**
	 * Serialises this error without Jackson so the servlet-level security handlers (which run before
	 * Spring MVC) produce exactly the same shape as controller errors.
	 */
	public String toJson() {
		StringBuilder json = new StringBuilder(256);
		json.append("{\"timestamp\":\"").append(timestamp).append('"');
		json.append(",\"status\":").append(status);
		json.append(",\"code\":\"").append(Text.escapeJson(code)).append('"');
		json.append(",\"message\":\"").append(Text.escapeJson(message)).append('"');
		json.append(",\"path\":\"").append(Text.escapeJson(path)).append('"');
		json.append(",\"details\":[");
		for (int i = 0; i < details.size(); i++) {
			FieldIssue issue = details.get(i);
			if (i > 0) {
				json.append(',');
			}
			json.append("{\"field\":\"").append(Text.escapeJson(issue.field())).append("\",\"message\":\"")
					.append(Text.escapeJson(issue.message())).append("\"}");
		}
		json.append("]}");
		return json.toString();
	}
}
