package com.homesbuilding.customersupport.domain;

/**
 * Account roles. Public registration only ever creates {@link #USER}; {@link #ADMIN} accounts can
 * only be created by the startup seeder (see {@code AdminSeeder}).
 */
public enum Role {
	USER,
	ADMIN
}
