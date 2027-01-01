package com.menusafe.menusafe.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService adminUsers(Environment environment, PasswordEncoder encoder) {
        String username = environment.getProperty("menusafe.admin.username", "");
        String password = environment.getProperty("menusafe.admin.password", "");
        var users = new InMemoryUserDetailsManager();
        if (username.isBlank() && password.isBlank()) {
            return users;
        }
        if (username.isBlank() || password.isBlank() || password.codePointCount(0, password.length()) < 16
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Yönetici adı ve en az 16 karakter, en fazla 72 bayt uzunluğunda parola gerekli.");
        }
        users.createUser(User.withUsername(username.strip()).password(encoder.encode(password))
                .roles("ADMIN").build());
        return users;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var login = new LoginUrlAuthenticationEntryPoint("/login");
        return http
                .csrf(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/login", "/css/**", "/js/**", "/images/**",
                                "/api/meals", "/api/meals/{id}").permitAll()
                        .requestMatchers("/admin", "/admin/**", "/api/meals", "/api/meals/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/admin", true)
                        .failureUrl("/login?error").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
                                reject(response, 401, "Yönetici oturumu gerekli.");
                            } else {
                                login.commence(request, response, exception);
                            }
                        })
                        .accessDeniedHandler((request, response, exception) ->
                                reject(response, 403, "İşlem reddedildi. Yetkinizi kontrol edin ve sayfayı yenileyin.")))
                .build();
    }

    private static void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\",\"errors\":[]}");
    }
}
