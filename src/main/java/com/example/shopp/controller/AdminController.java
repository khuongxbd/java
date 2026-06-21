package com.example.shopp.controller;

import com.example.shopp.model.ChatMessage;
import com.example.shopp.model.Order;
import com.example.shopp.model.Product;
import com.example.shopp.model.User;
import com.example.shopp.repository.OrderRepository;
import com.example.shopp.repository.ProductRepository;
import com.example.shopp.repository.UserRepository;
import com.example.shopp.repository.ChatRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

        // Gửi danh sách sản phẩm sắp hết hàng (Số lượng < 5) sang làm thông báo alert
        List<Product> lowStockProducts = productRepository.findAll().stream()
                .filter(p -> p.getQuantity() != null && p.getQuantity() <= 5).toList();
        model.addAttribute("notifications", lowStockProducts);

        // Nạp sẵn dữ liệu cho các tab
        model.addAttribute("products", productRepository.findAll());
        model.addAttribute("staffs", userRepository.findByAdminId(admin.getId()));

        List<Order> histories = orderRepository.findAllByOrderByOrderDateDesc();
        model.addAttribute("histories", histories);

        return "admin/dashboard";
    }

    // --- 2. XỬ LÝ HÀNG HÓA (XEM, THÊM, SỬA, XÓA + ẢNH) ---
    @PostMapping("/products/save")
    public String saveProduct(@ModelAttribute Product product,
                              @RequestParam("imageFile") MultipartFile file,
                              @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // 1. Gán lại ID Admin đang đăng nhập để tránh mất dữ liệu
            User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
            product.setAdminId(admin.getId());

            // 2. Xử lý ảnh (dùng đường dẫn ngoài project)
            if (!file.isEmpty()) {
                String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
                // Lưu ra ngoài thư mục project để không bị lỗi 404
                Path uploadPath = Paths.get("D:/shopp-uploads/");
                if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);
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
        return "redirect:/admin/dashboard";
    }

    private void deleteOldImage(Long id) {
        productRepository.findById(id).ifPresent(p -> {
            if (p.getImage() != null) {
                try {
                    // Đường dẫn file thực tế trên ổ cứng (cần sửa lại cho khớp với UPLOAD_DIR)
                    Path path = Paths.get(UPLOAD_DIR).resolve(p.getImage().replace("/uploads/", ""));
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    System.out.println("Không thể xóa file ảnh cũ: " + e.getMessage());
                }
            }
        });
    }

    @PostMapping("/staffs/save")
    public String saveStaff(@ModelAttribute User staff) {
        // 1. Cố định quyền là nhân viên
        staff.setRole("STAFF");

        // 2. Lấy ID của Admin (đã được HTML form tự động truyền lên qua thẻ hidden)
        String currentAdminId = staff.getAdminId();

        // 3. Đếm số lượng nhân viên hiện tại của RIÊNG admin này
        long currentStaffCount = userRepository.countByRoleAndAdminId("STAFF", currentAdminId);

        // 4. Tạo ID mới = (Số thứ tự tiếp theo) + (ID của Admin)
        // Ví dụ: currentAdminId là "avd", đã có 2 nhân viên -> (2 + 1) + "avd" = "3avd"
        String generatedId = (currentStaffCount + 1) + currentAdminId;

        // 5. Gán ID vừa chế tạo vào nhân viên
        staff.setId(generatedId);

        String encodedPassword = passwordEncoder.encode(staff.getPassword());
        staff.setPassword(encodedPassword);

        // 6. Lưu vào cơ sở dữ liệu
        userRepository.save(staff);

        return "redirect:/admin/dashboard";
    }

    // 3. Xử lý xóa tài khoản nhân viên theo ID
    @GetMapping("/staffs/delete/{id}")
    public String deleteStaff(@PathVariable String id) {
        // Thực hiện xóa tài khoản nhân viên khỏi hệ thống
        userRepository.deleteById(id);

        return "redirect:/admin/dashboard";
    }

    @GetMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable Long id) {
        productRepository.deleteById(id);
        return "redirect:/admin/dashboard?tab=products";
    }

    @GetMapping("/staffs/details/{id}")
    public String viewStaffDetails(@PathVariable String id, Model model) {
        User staff = userRepository.findById(id).orElseThrow();
        List<Order> orders = orderRepository.findByStaffId(id);

        model.addAttribute("staff", staff);
        model.addAttribute("orders", orders);

        // Tính tổng doanh số nhân viên này đã bán
        double totalRevenue = orders.stream().mapToDouble(o -> o.getTotalPrice()).sum();
        model.addAttribute("totalRevenue", totalRevenue);

        return "admin/staff-details";
    }


    // --- 3. BÁO CÁO THỐNG KÊ DOANH THU ---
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

    // --- 4. CẬP NHẬT THÔNG TIN CÁ NHÂN (TÊN + ẢNH ĐẠI DIỆN) ---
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
            // Bạn có thể thêm trường avatar vào đối tượng User để lưu lại
        }
        userRepository.save(admin);
        return "redirect:/admin/dashboard?tab=profile";
    }

    // Lấy danh sách tin nhắn để hiển thị lên màn hình
    @GetMapping("/chat/messages")
    @ResponseBody
    public List<ChatMessage> getMessages(@AuthenticationPrincipal UserDetails userDetails) {
        User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        // Admin muốn xem hết tin nhắn của cửa hàng mình
        return chatRepository.findByAdminGroupIdOrderByTimestampAsc(admin.getId());
    }

    // Gửi tin nhắn
    @PostMapping("/chat/send")
    @ResponseBody
    public String sendMessage(@RequestParam String receiver,
                              @RequestParam String content,
                              @AuthenticationPrincipal UserDetails userDetails) {
        User admin = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        ChatMessage msg = new ChatMessage();
        msg.setSender(userDetails.getUsername());
        msg.setContent(content);
        msg.setReceiver(receiver); // "ALL" hoặc username
        msg.setAdminGroupId(admin.getId()); // Gán theo ID của admin đang login

        chatRepository.save(msg);
        return "success";
    }
}