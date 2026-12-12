package com.homesbuilding.customersupport.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homesbuilding.customersupport.dto.UserResponse;
import com.homesbuilding.customersupport.exception.ApiException;
import com.homesbuilding.customersupport.repository.UserRepository;
import com.homesbuilding.customersupport.security.AuthenticatedUser;

@Service
public class UserService {

	private final UserRepository users;

	public UserService(UserRepository users) {
		this.users = users;
	}

	@Transactional(readOnly = true)
	public UserResponse profile(AuthenticatedUser actor) {
		return users.findById(actor.id()).map(UserResponse::from).orElseThrow(ApiException::invalidToken);
	}
}
