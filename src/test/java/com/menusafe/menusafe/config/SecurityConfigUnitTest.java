package com.menusafe.menusafe.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigUnitTest {
    private final SecurityConfig config = new SecurityConfig();
    private final MockEnvironment environment = new MockEnvironment();

    @Test
    void missingConfigurationCreatesNoDefaultAdmin() {
        var users = config.adminUsers(environment, config.passwordEncoder());

        assertThatThrownBy(() -> users.loadUserByUsername("admin"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void usernameAloneCannotEnableAdministration() {
        environment.setProperty("menusafe.admin.username", "manager");
        expectInvalidConfiguration();
    }

    @Test
    void passwordAloneCannotEnableAdministration() {
        environment.setProperty("menusafe.admin.password", "x".repeat(16));
        expectInvalidConfiguration();
    }

    @Test
    void rejectsFifteenCharacters() {
        configure("x".repeat(15));
        expectInvalidConfiguration();
    }

    @Test
    void supplementaryCharactersCountOnceEvenWhenTheyOccupyTwoUtf16Units() {
        configure("🍋".repeat(8));
        expectInvalidConfiguration();
    }

    @Test
    void rejectsSeventyThreeUtf8BytesEvenWithFewerCharacters() {
        configure("ş".repeat(36) + "a");
        expectInvalidConfiguration();
    }

    @Test
    void acceptsExactlySixteenCharacters() {
        expectEncodedAdmin("a".repeat(16));
    }

    @Test
    void acceptsExactlySeventyTwoUtf8Bytes() {
        expectEncodedAdmin("ş".repeat(36));
    }

    private void configure(String password) {
        environment.setProperty("menusafe.admin.username", "manager");
        environment.setProperty("menusafe.admin.password", password);
    }

    private void expectInvalidConfiguration() {
        assertThatThrownBy(() -> config.adminUsers(environment, config.passwordEncoder()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void expectEncodedAdmin(String password) {
        configure(password);
        var encoder = config.passwordEncoder();

        var admin = config.adminUsers(environment, encoder).loadUserByUsername("manager");

        assertThat(admin.getPassword()).isNotEqualTo(password);
        assertThat(encoder.matches(password, admin.getPassword())).isTrue();
        assertThat(admin.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }
}
