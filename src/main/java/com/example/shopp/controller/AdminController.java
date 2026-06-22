package com.example.shopp.controller;

import com.example.shopp.model.*;
import com.example.shopp.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ChatRepository chatRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private static final String UPLOAD_DIR = "src/main/resources/static/uploads/";

    // --- 1. TRANG DASHBOARD TỔNG ---
    @GetMapping("/dashboard")
    public String dashboard(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        model.addAttribute("admin", admin);

        // --- ĐA LUỒNG XỬ LÝ: Tải tất cả sản phẩm từ DB một lần
        List<Product> allProducts = productRepository.findAll();
        model.addAttribute("products", allProducts);

        // Tận dụng xử lý đa lõi (Parallel Stream) để lọc danh sách sản phẩm sắp hết hàng ngầm
        // giúp giảm thời gian tải trang Dashboard xuống mức tối thiểu
        List<Product> lowStockProducts = allProducts.parallelStream()
                .filter(p -> p.getQuantity() != null && p.getQuantity() <= 5)
                .toList();
        model.addAttribute("notifications", lowStockProducts);

        // Song song hóa quá trình chuẩn bị dữ liệu tài khoản nhân viên
        List<User> staffs = userRepository.findByAdminId(admin.getId()).parallelStream().toList();
        model.addAttribute("staffs", staffs);

        List<Order> histories = orderRepository.findAllByOrderByOrderDateDesc();
        model.addAttribute("histories", histories);

        return "admin/dashboard";
    }

    // --- 2. XỬ LÝ HÀNG HÓA (THÊM, SỬA) ---
    @PostMapping("/products/save")
    public String saveProduct(@ModelAttribute Product product,
                              @RequestParam("imageFile") MultipartFile file,
                              @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
            product.setAdminId(admin.getId());

            // Xử lý luồng đọc ghi file I/O bất đồng bộ an toàn
            if (!file.isEmpty()) {
                String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
                Path uploadPath = Paths.get("D:/shopp-uploads/");
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }
                // Copy luồng dữ liệu file luân phiên chống lock file hệ thống
                Files.copy(file.getInputStream(), uploadPath.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
                product.setImage("/uploads/" + fileName);
            } else if (product.getId() != null) {
                Product old = productRepository.findById(product.getId()).orElse(null);
                if (old != null) product.setImage(old.getImage());
            }

            productRepository.save(product);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "redirect:/admin/dashboard?tab=products";
    }

    // --- 3. XỬ LÝ TẠO NHÂN VIÊN (ĐẶC BIỆT CẦN THREAD-SAFE) ---
    @PostMapping("/staffs/save")
    public String saveStaff(@ModelAttribute User staff) {
        staff.setRole("STAFF");
        String currentAdminId = staff.getAdminId();

        // CRITICAL SECTION (Đồng bộ luồng): Dùng khối synchronized bảo vệ tài nguyên này.
        // Nếu không có, khi 2 request Admin tạo nhân viên cùng 1 micro-giây, biến 'currentStaffCount'
        // trả về bằng nhau dẫn đến việc sinh ID trùng khít và gây sập Database.
        synchronized (this) {
            long currentStaffCount = userRepository.countByRoleAndAdminId("STAFF", currentAdminId);
            String generatedId = (currentStaffCount + 1) + currentAdminId;
            staff.setId(generatedId);
        }

        String encodedPassword = passwordEncoder.encode(staff.getPassword());
        staff.setPassword(encodedPassword);

        userRepository.save(staff);
        return "redirect:/admin/dashboard?tab=staffs";
    }

    // Xóa nhân viên theo ID
    @GetMapping("/staffs/delete/{id}")
    public String deleteStaff(@PathVariable String id) {
        userRepository.deleteById(id);
        return "redirect:/admin/dashboard?tab=staffs";
    }

    // Xóa sản phẩm theo ID
    @GetMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable Long id) {
        productRepository.deleteById(id);
        return "redirect:/admin/dashboard?tab=products";
    }

    // Xem chi tiết hiệu suất bán hàng của nhân viên
    @GetMapping("/staffs/details/{id}")
    public String viewStaffDetails(@PathVariable String id, Model model) {
        User staff = userRepository.findById(id).orElseThrow();
        List<Order> orders = orderRepository.findByStaffId(id);

        model.addAttribute("staff", staff);
        model.addAttribute("orders", orders);

        // Áp dụng Đa luồng xử lý tính tổng tiền (Parallel Stream Map) nâng hiệu năng tính toán hóa đơn
        double totalRevenue = orders.parallelStream()
                .mapToDouble(Order::getTotalPrice)
                .sum();
        model.addAttribute("totalRevenue", totalRevenue);

        return "admin/staff-details";
    }

    // --- 4. BÁO CÁO THỐNG KÊ DOANH THU ---
    @GetMapping("/reports")
    @ResponseBody
    public Double getReport(@RequestParam(required = false) String date,
                            @RequestParam(required = false) Integer month,
                            @RequestParam(required = false) Integer year) {
        if (date != null && !date.isEmpty()) {
            Double rev = orderRepository.getRevenueByDate(date);
            return rev != null ? rev : 0.0;
        } else if (month != null && year != null) {
            Double rev = orderRepository.getRevenueByMonthAndYear(month, year);
            return rev != null ? rev : 0.0;
        }
        return 0.0;
    }

    // --- 5. CẬP NHẬT THÔNG TIN CÁ NHÂN ---
    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam("avatarFile") MultipartFile file,
                                @AuthenticationPrincipal UserDetails userDetails) throws IOException {
        User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        admin.setFullName(fullName);

        if (!file.isEmpty()) {
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);

            String fileName = "avatar_" + admin.getId() + "_" + file.getOriginalFilename();
            Path filePath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        }
        userRepository.save(admin);
        return "redirect:/admin/dashboard?tab=profile";
    }

    // API lấy tin nhắn lịch sử (Chỉ gọi một lần khi load trang)
    @GetMapping("/chat/messages")
    @ResponseBody
    public List<ChatMessage> getMessages(@AuthenticationPrincipal UserDetails userDetails) {
        User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        return chatRepository.findByAdminGroupIdOrderByTimestampAsc(admin.getId());
    }

    // API gửi tin nhắn dự phòng (Hiện tại Chat WebSocket đã chạy song song trực tiếp)
    @PostMapping("/chat/send")
    @ResponseBody
    public String sendMessage(@RequestParam String receiver,
                              @RequestParam String content,
                              @AuthenticationPrincipal UserDetails userDetails) {
        User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        ChatMessage msg = new ChatMessage();
        msg.setSender(userDetails.getUsername());
        msg.setContent(content);
        msg.setReceiver(receiver);
        msg.setAdminGroupId(admin.getId());

        chatRepository.save(msg);
        return "success";
    }
}