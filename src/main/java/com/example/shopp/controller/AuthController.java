package com.example.shopp.controller;

import com.example.shopp.model.User;
import com.example.shopp.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Controller
public class AuthController {

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    // Trang đăng nhập
    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    // Trang dashboard sau đăng nhập
    @GetMapping("/dashboard")
    public String dashboardPage() {
        return "index";
    }

    // Trang đăng ký
    @GetMapping("/register")
    public String registerPage() {
        return "auth/register";
    }

    // Xử lý đăng ký
    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                               @RequestParam String password,
                               @RequestParam String fullName,
                               Model model) {

        // Kiểm tra username đã tồn tại chưa
        if (userRepository.findByUsername(username).isPresent()) {
            model.addAttribute("error", "Tên đăng nhập '" + username + "' đã được sử dụng!");
            return "auth/register";
        }

        // Kiểm tra độ dài mật khẩu
        if (password.length() < 3) {
            model.addAttribute("error", "Mật khẩu phải có ít nhất 3 ký tự!");
            return "auth/register";
        }

        // Tạo user mới với role STAFF
        User newUser = new User();
        newUser.setId(UUID.randomUUID().toString().substring(0, 8));
        newUser.setUsername(username);
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setFullName(fullName);
        newUser.setRole("STAFF");

        userRepository.save(newUser);

        model.addAttribute("success", "Đăng ký thành công! Vui lòng đăng nhập.");
        return "auth/register";
    }
}
