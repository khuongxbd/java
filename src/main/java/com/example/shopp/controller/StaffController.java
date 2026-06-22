package com.example.shopp.controller;

import com.example.shopp.model.*;
import com.example.shopp.repository.*;
import com.example.shopp.service.InvoiceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/staff")
@EnableAsync // Kích hoạt tính năng xử lý Bất đồng bộ / Đa luồng ngầm của Spring Boot
public class StaffController {

    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ChatRepository chatRepository;
    @Autowired private InvoiceService invoiceService;

    // --- 1. GIAO DIỆN CHÍNH CỦA NHÂN VIÊN ---
    @GetMapping("/dashboard")
    public String dashboard(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        User staff = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        model.addAttribute("staff", staff);

        User manager = staff.getAdminId() != null ? userRepository.findById(staff.getAdminId()).orElse(null) : null;
        model.addAttribute("manager", manager);

        List<Product> products = productRepository.findAll();
        model.addAttribute("products", products);

        // --- ĐA LUỒNG XỬ LÝ: Lọc cảnh báo kho nhanh bằng Stream song song (Parallel Stream)
        // Giúp tăng tốc độ xử lý khi số lượng sản phẩm lên tới hàng ngàn món
        List<Product> lowStockProducts = products.parallelStream()
                .filter(p -> p.getQuantity() != null && p.getQuantity() <= 5)
                .toList();
        model.addAttribute("notifications", lowStockProducts);

        List<Order> personalHistories = orderRepository.findByStaffId(staff.getId());
        model.addAttribute("histories", personalHistories);

        List<User> colleagues = staff.getAdminId() != null
                ? userRepository.findByAdminId(staff.getAdminId()).parallelStream()
                    .filter(u -> !u.getUsername().equals(staff.getUsername()))
                    .toList()
                : List.of();
        model.addAttribute("colleagues", colleagues);

        return "staff/dashboard";
    }

    // --- 2. XỬ LÝ ĐẶT HÀNG & TẠO HÓA ĐƠN (POS) ---
    @PostMapping("/orders/save")
    @ResponseBody
    public ResponseEntity<?> checkoutOrder(@RequestParam String customerName,
                                           @RequestParam List<Long> productIds,
                                           @RequestParam List<Integer> quantities,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User staff = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

            Order order = new Order();
            order.setCustomerName(customerName);
            order.setOrderDate(LocalDateTime.now());
            order.setStaff(staff);

            List<OrderItem> orderItems = new ArrayList<>();
            double totalPrice = 0.0;

            // Đồng bộ hóa (Thread-safe) quá trình trừ kho hàng để tránh lỗi "Race Condition"
            // khi có 2 luồng nhân viên cùng bấm bán 1 mặt hàng tại một thời điểm cực ngắn
            synchronized (this) {
                for (int i = 0; i < productIds.size(); i++) {
                    Product product = productRepository.findById(productIds.get(i)).orElseThrow();
                    int sellQty = quantities.get(i);

                    if (product.getQuantity() < sellQty) {
                        return ResponseEntity.badRequest().body("Sản phẩm '" + product.getName() + "' không đủ số lượng trong kho!");
                    }

                    product.setQuantity(product.getQuantity() - sellQty);
                    productRepository.save(product);

                    OrderItem item = new OrderItem();
                    item.setProduct(product);
                    item.setQuantity(sellQty);
                    item.setPrice(product.getPrice());
                    orderItems.add(item);

                    totalPrice += product.getPrice() * sellQty;
                }
            }

            order.setItems(orderItems);
            order.setTotalPrice(totalPrice);
            orderRepository.save(order);

            // Xuất hóa đơn ra file text
            String invoicePath = "";
            try {
                invoicePath = invoiceService.exportInvoice(order);
                order.setInvoicePath(invoicePath);
                orderRepository.save(order);
            } catch (Exception ex) {
                System.out.println(">> [INVOICE] Không thể xuất file hóa đơn: " + ex.getMessage());
            }

            // Phản hồi JSON sạch về cho AJAX
            Map<String, String> response = new HashMap<>();
            response.put("status", "SUCCESS");
            response.put("message", "Đã xuất hóa đơn và thanh toán thành công!");
            response.put("invoicePath", invoicePath);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Lỗi hệ thống: " + e.getMessage());
        }
    }

    // --- 3. THAY ĐỔI HỒ SƠ & CA LÀM VIỆC ---
    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam String workingTime,
                                @AuthenticationPrincipal UserDetails userDetails) {
        User staff = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        staff.setFullName(fullName);
        staff.setWorkingTime(workingTime);
        userRepository.save(staff);
        return "redirect:/staff/dashboard?tab=profile";
    }

    // --- 4. API TẢI FILE HÓA ĐƠN ---
    @GetMapping("/orders/invoice/{id}")
    public ResponseEntity<Resource> downloadInvoice(@PathVariable Long id) {
        Order order = orderRepository.findById(id).orElseThrow();
        if (order.getInvoicePath() == null || order.getInvoicePath().isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        File file = new File(order.getInvoicePath());
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        FileSystemResource resource = new FileSystemResource(file);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + file.getName())
                .contentType(MediaType.TEXT_PLAIN)
                .body(resource);
    }

    // --- 5. API TẢI LỊCH SỬ TIN NHẮN CHAT NỘI BỘ (CHỈ GỌI 1 LẦN KHI LOAD TRANG) ---
    @GetMapping("/chat/messages")
    @ResponseBody
    public List<ChatMessage> getMessages(@AuthenticationPrincipal UserDetails userDetails) {
        User staff = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        return chatRepository.findByAdminGroupIdOrderByTimestampAsc(staff.getAdminId());
    }

    // --- 5. API DỰ PHÒNG GỬI TIN NHẮN (HIỆN TẠI ĐÃ CÓ WEBSOCKET TRỰC TIẾP THAY THẾ) ---
    @PostMapping("/chat/send")
    @ResponseBody
    public String sendMessage(@RequestParam String receiver,
                              @RequestParam String content,
                              @AuthenticationPrincipal UserDetails userDetails) {
        User staff = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();

        ChatMessage msg = new ChatMessage();
        msg.setSender(userDetails.getUsername());
        msg.setContent(content);
        msg.setReceiver(receiver);
        msg.setAdminGroupId(staff.getAdminId());

        chatRepository.save(msg);
        return "success";
    }
}