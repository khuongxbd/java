package com.example.shopp.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.Set;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        String role = authentication.getAuthorities().toString(); // Lấy quyền: [ROLE_ADMIN] hoặc [ROLE_STAFF]

        if (role.contains("ROLE_ADMIN")) {
            response.sendRedirect("/admin/dashboard");
        } else if (role.contains("ROLE_STAFF")) {
            response.sendRedirect("/staff/dashboard");
        } else {
            response.sendRedirect("/login");
        }
    }
}