package com.homesbuilding.customersupport.dto;

/** One validation problem, tied to the request field that caused it. */
public record FieldIssue(String field, String message) {
}
