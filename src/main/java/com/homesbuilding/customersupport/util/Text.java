package com.homesbuilding.customersupport.util;

import java.util.Locale;

/** Small null-safe text helpers shared by DTOs and services. */
public final class Text {

	private Text() {
	}

	/** Strips leading/trailing whitespace; null stays null. */
	public static String strip(String value) {
		return value == null ? null : value.strip();
	}

	/** Canonical form of an email address: trimmed and lower-cased. Null stays null. */
	public static String normaliseEmail(String email) {
		return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
	}

	/** Escapes a value for use inside a JSON string literal (used by the security filters, which run outside MVC). */
	public static String escapeJson(String value) {
		if (value == null) {
			return "";
		}
		StringBuilder out = new StringBuilder(value.length() + 8);
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '"' -> out.append("\\\"");
				case '\\' -> out.append("\\\\");
				case '\n' -> out.append("\\n");
				case '\r' -> out.append("\\r");
				case '\t' -> out.append("\\t");
				case '\b' -> out.append("\\b");
				case '\f' -> out.append("\\f");
				default -> {
					if (c < 0x20) {
						out.append(String.format("\\u%04x", (int) c));
					}
					else {
						out.append(c);
					}
				}
			}
		}
		return out.toString();
	}
}
