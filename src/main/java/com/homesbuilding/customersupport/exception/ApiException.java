package com.homesbuilding.customersupport.exception;

import java.util.List;

import com.homesbuilding.customersupport.domain.TicketStatus;
import com.homesbuilding.customersupport.dto.FieldIssue;

/** Business-level failure that maps directly onto an HTTP status and error code. */
public class ApiException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final ErrorCode code;
	private final transient List<FieldIssue> details;

	public ApiException(ErrorCode code, String message) {
		this(code, message, List.of());
	}

	public ApiException(ErrorCode code, String message, List<FieldIssue> details) {
		super(message);
		this.code = code;
		this.details = details == null ? List.of() : List.copyOf(details);
	}

	public ErrorCode getCode() {
		return code;
	}

	public List<FieldIssue> getDetails() {
		return details;
	}

	public static ApiException validation(String field, String message) {
		return new ApiException(ErrorCode.VALIDATION_ERROR, "Request validation failed",
				List.of(new FieldIssue(field, message)));
	}

	public static ApiException validation(List<FieldIssue> issues) {
		return new ApiException(ErrorCode.VALIDATION_ERROR, "Request validation failed", issues);
	}

	public static ApiException invalidCredentials() {
		return new ApiException(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password");
	}

	public static ApiException invalidToken() {
		return new ApiException(ErrorCode.INVALID_TOKEN, "Access token is invalid");
	}

	public static ApiException emailTaken() {
		return new ApiException(ErrorCode.EMAIL_ALREADY_EXISTS, "An account with this email already exists");
	}

	public static ApiException forbidden(String message) {
		return new ApiException(ErrorCode.ACCESS_DENIED, message);
	}

	public static ApiException ticketNotFound(Long id) {
		return new ApiException(ErrorCode.TICKET_NOT_FOUND, "Ticket " + id + " was not found");
	}

	public static ApiException invalidTransition(TicketStatus from, TicketStatus to) {
		String allowed = from.allowedNext().isEmpty() ? "none (this status is final)"
				: from.allowedNext().stream().map(Enum::name).reduce((a, b) -> a + ", " + b).orElse("none");
		return new ApiException(ErrorCode.INVALID_STATUS_TRANSITION,
				"Cannot change ticket status from " + from + " to " + to,
				List.of(new FieldIssue("status", "Allowed next status from " + from + ": " + allowed)));
	}
}
