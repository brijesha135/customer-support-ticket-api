package com.homesbuilding.customersupport.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.homesbuilding.customersupport.dto.UserResponse;
import com.homesbuilding.customersupport.security.AuthenticatedUser;
import com.homesbuilding.customersupport.service.UserService;

@RestController
@RequestMapping("/api/v1")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping("/me")
	public UserResponse me(Authentication authentication) {
		return userService.profile(AuthenticatedUser.from(authentication));
	}
}
