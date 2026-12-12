package com.homesbuilding.customersupport.dto;

import java.time.Instant;

import com.homesbuilding.customersupport.domain.Role;
import com.homesbuilding.customersupport.domain.User;

/** Public view of an account. It never contains password or hash data. */
public record UserResponse(Long id, String name, String email, Role role, Instant createdAt) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
				user.getCreatedAt());
	}
}
