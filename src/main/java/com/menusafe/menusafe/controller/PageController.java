package com.menusafe.menusafe.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping("/")
    public String menu(@Value("${RENDER_GIT_COMMIT:}") String commit, HttpServletResponse response) {
        if (commit.matches("[0-9a-f]{40}")) {
            response.setHeader("X-MenuSafe-Commit", commit);
        }
        return "menu";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/admin")
    public String admin() {
        return "admin";
    }
}
