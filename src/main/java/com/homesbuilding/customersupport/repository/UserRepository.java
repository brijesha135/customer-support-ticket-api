package com.homesbuilding.customersupport.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.homesbuilding.customersupport.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);
}
