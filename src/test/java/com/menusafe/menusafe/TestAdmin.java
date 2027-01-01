package com.menusafe.menusafe;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.UUID;

public interface TestAdmin {
    String USERNAME = "integration-admin";
    String PASSWORD = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void credentials(DynamicPropertyRegistry registry) {
        registry.add("menusafe.admin.username", () -> USERNAME);
        registry.add("menusafe.admin.password", () -> PASSWORD);
    }
}
