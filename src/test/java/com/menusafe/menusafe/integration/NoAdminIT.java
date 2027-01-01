package com.menusafe.menusafe.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"menusafe.admin.username=", "menusafe.admin.password=",
        "RENDER_GIT_COMMIT=0123456789abcdef0123456789abcdef01234567"})
@AutoConfigureMockMvc
class NoAdminIT {
    @Autowired
    private MockMvc mvc;

    @Test
    void menuAndFilteredMealsRemainPublicWithoutAdmin() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("menu"))
                .andExpect(header().string("X-MenuSafe-Commit", "0123456789abcdef0123456789abcdef01234567"));
        mvc.perform(get("/api/meals").param("search", "pide").param("excludeAllergens", "MILK"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }

    @Test
    void panelRequiresLoginAndNoDefaultAccountCanSignIn() throws Exception {
        mvc.perform(get("/admin")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/login").with(csrf()).param("username", "admin").param("password", "admin"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void writesRemainBlockedEvenWithValidCsrf(String method) throws Exception {
        String path = method.equals("POST") ? "/api/meals" : "/api/meals/1";
        mvc.perform(request(HttpMethod.valueOf(method), path).with(csrf().asHeader()))
                .andExpect(status().isUnauthorized()).andExpect(unauthenticated());
    }
}
