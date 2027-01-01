package com.menusafe.menusafe.integration;

import com.menusafe.menusafe.TestAdmin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIT implements TestAdmin {
    @Autowired
    private MockMvc mvc;

    private MockHttpServletRequestBuilder write(String method) {
        return request(HttpMethod.valueOf(method), method.equals("POST") ? "/api/meals" : "/api/meals/1");
    }

    @Test
    void anonymousVisitorsCanOpenMenuAndSearch() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("menu"));
        mvc.perform(get("/api/meals").param("search", "pide")).andExpect(status().isOk());
    }

    @Test
    void adminRedirectsAnonymousVisitorsToLogin() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void authenticatedNonAdminCannotOpenPanel() throws Exception {
        mvc.perform(get("/admin").with(user("visitor"))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void anonymousWritesRequireAuthenticationEvenWithCsrf(String method) throws Exception {
        mvc.perform(write(method).with(csrf().asHeader())).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Yönetici oturumu gerekli."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void writesRequireAdminRole(String method) throws Exception {
        mvc.perform(write(method).with(user("visitor")).with(csrf().asHeader()))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void adminWritesRequireCsrf(String method) throws Exception {
        mvc.perform(write(method).with(user(USERNAME).roles("ADMIN"))).andExpect(status().isForbidden());
    }

    @Test
    void invalidCsrfHeaderIsRejected() throws Exception {
        mvc.perform(write("DELETE").with(user(USERNAME).roles("ADMIN")).with(csrf().asHeader().useInvalidToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginRequiresCsrf() throws Exception {
        mvc.perform(post("/login").param("username", USERNAME).param("password", PASSWORD))
                .andExpect(status().isForbidden()).andExpect(unauthenticated());
    }

    @Test
    void wrongPasswordDoesNotOpenSession() throws Exception {
        mvc.perform(post("/login").with(csrf()).param("username", USERNAME).param("password", "wrong"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
    }

    @Test
    void loginGrantsPanelAccessAndOnlyCsrfProtectedLogoutEndsSession() throws Exception {
        var session = (MockHttpSession) mvc.perform(post("/login").with(csrf())
                        .param("username", USERNAME).param("password", PASSWORD))
                .andExpect(redirectedUrl("/admin")).andExpect(authenticated().withRoles("ADMIN"))
                .andReturn().getRequest().getSession(false);
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/admin").session(session)).andExpect(status().isOk()).andExpect(view().name("admin"));
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertThat(session.isInvalid()).isTrue();
    }
}
