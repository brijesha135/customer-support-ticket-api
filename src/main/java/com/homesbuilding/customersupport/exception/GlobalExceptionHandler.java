package com.homesbuilding.customersupport.exception;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.homesbuilding.customersupport.dto.ApiError;
import com.homesbuilding.customersupport.dto.FieldIssue;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Converts every failure raised inside Spring MVC into the common {@link ApiError} body.
 * Stack traces are logged on the server but never sent to the client.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<ApiError> handleApi(ApiException ex, HttpServletRequest request) {
		return build(ex.getCode(), ex.getMessage(), request, ex.getDetails());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleBodyValidation(MethodArgumentNotValidException ex,
			HttpServletRequest request) {
		List<FieldIssue> issues = new ArrayList<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			issues.add(new FieldIssue(error.getField(), error.getDefaultMessage()));
		}
		for (ObjectError error : ex.getBindingResult().getGlobalErrors()) {
			issues.add(new FieldIssue(error.getObjectName(), error.getDefaultMessage()));
		}
		return build(ErrorCode.VALIDATION_ERROR, "Request validation failed", request, issues);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException ex,
			HttpServletRequest request) {
		return build(ErrorCode.MALFORMED_REQUEST, "Request body is missing or is not valid JSON", request,
				List.of());
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		return build(ErrorCode.VALIDATION_ERROR, "Request validation failed", request,
				List.of(new FieldIssue(ex.getName(), "has an invalid value")));
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ApiError> handleMissingParam(MissingServletRequestParameterException ex,
			HttpServletRequest request) {
		return build(ErrorCode.VALIDATION_ERROR, "Request validation failed", request,
				List.of(new FieldIssue(ex.getParameterName(), "is required")));
	}

	@ExceptionHandler(ServletRequestBindingException.class)
	public ResponseEntity<ApiError> handleBinding(ServletRequestBindingException ex, HttpServletRequest request) {
		return build(ErrorCode.VALIDATION_ERROR, "Request is missing a required value", request, List.of());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiError> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		return build(ErrorCode.METHOD_NOT_ALLOWED, "HTTP method " + ex.getMethod() + " is not supported here",
				request, List.of());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ApiError> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {
		return build(ErrorCode.UNSUPPORTED_MEDIA_TYPE, "Content type must be application/json", request,
				List.of());
	}

	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	public ResponseEntity<ApiError> handleNotAcceptable(HttpMediaTypeNotAcceptableException ex,
			HttpServletRequest request) {
		return build(ErrorCode.NOT_ACCEPTABLE, "This API only produces application/json", request, List.of());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
		return build(ErrorCode.NOT_FOUND, "Resource not found", request, List.of());
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return build(ErrorCode.ACCESS_DENIED, "You do not have permission to perform this action", request,
				List.of());
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
		return build(ErrorCode.AUTHENTICATION_REQUIRED, "Authentication is required to access this resource",
				request, List.of());
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	public ResponseEntity<ApiError> handleOptimisticLock(OptimisticLockingFailureException ex,
			HttpServletRequest request) {
		return build(ErrorCode.CONCURRENT_MODIFICATION,
				"The resource was modified by someone else. Reload it and try again", request, List.of());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex,
			HttpServletRequest request) {
		log.warn("Data integrity violation on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return build(ErrorCode.DATA_CONFLICT, "The request conflicts with existing data", request, List.of());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return build(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred. Please try again later", request,
				List.of());
	}

	private ResponseEntity<ApiError> build(ErrorCode code, String message, HttpServletRequest request,
			List<FieldIssue> details) {
		ApiError body = ApiError.of(code, message, request.getRequestURI(), details);
		return ResponseEntity.status(code.status()).body(body);
	}
}
