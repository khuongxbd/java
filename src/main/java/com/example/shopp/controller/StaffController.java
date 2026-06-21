package com.example.shopp.controller;

import org.springframework.ui.Model;
import com.example.shopp.model.User;
import com.example.shopp.repository.ChatRepository;
import com.example.shopp.repository.ProductRepository;
import com.example.shopp.repository.UserRepository;
import com.example.shopp.service.StaffService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/staff")
public class StaffController {
    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ChatRepository chatRepository;
    @Autowired private StaffService staffService; // Gọi service để chạy Thread ngầm

    @GetMapping("/dashboard")
    public String dashboard(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        User staff = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        // Chỉ lấy sản phẩm có adminId trùng với admin của nhân viên
        model.addAttribute("products", productRepository.findByAdminId(staff.getAdminId()));
        model.addAttribute("staff", staff);
        return "staff/dashboard";
    }

    // Bán hàng (Gọi service xử lý ngầm)
    @PostMapping("/sell")
    public String sell(@RequestParam Long productId, @AuthenticationPrincipal UserDetails userDetails) {
        staffService.processOrderAsync(productId, userDetails.getUsername()); // Chạy Thread ngầm
        return "redirect:/staff/dashboard?success";
    }
}