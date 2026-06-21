package com.example.shopp.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    // Khi gõ localhost:8080/login sẽ nhảy vào file login.html
    @GetMapping("/login")
    public String loginPage() {
        return "auth/login"; // Tìm file trong thư mục: src/main/resources/templates/auth/login.html
    }

    // Khi đăng nhập thành công sẽ nhảy vào đây
    @GetMapping("/dashboard")
    public String dashboardPage() {
        return "index"; // Tìm file trong thư mục: src/main/resources/templates/index.html
    }
}