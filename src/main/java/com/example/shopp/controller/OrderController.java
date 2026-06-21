package com.example.shopp.controller;

import com.example.shopp.model.Order;
import com.example.shopp.model.OrderItem;
import com.example.shopp.model.Product;
import com.example.shopp.repository.OrderRepository;
import com.example.shopp.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/sales")
public class OrderController {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    // 1. Hiển thị giao diện quầy bán hàng (Cả Admin và Staff đều vào được)
    @GetMapping
    public String salesPage(Model model) {
        model.addAttribute("products", productRepository.findAll());
        return "sales/index"; // Mở file src/main/resources/templates/sales/index.html
    }

    // 2. Xử lý nghiệp vụ Thanh toán hóa đơn
    @PostMapping("/checkout")
    public String checkout(@RequestParam("customerName") String customerName,
                           @RequestParam("productId") Long productId,
                           @RequestParam("quantity") Integer quantity,
                           RedirectAttributes redirectAttributes) {

        // Tìm sản phẩm trong kho
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            redirectAttributes.addFlashAttribute("error", "Sản phẩm không tồn tại trên hệ thống!");
            return "redirect:/sales";
        }

        // Kiểm tra xem kho còn đủ hàng để bán không
        if (product.getQuantity() < quantity) {
            redirectAttributes.addFlashAttribute("error", "Không thể thanh toán! Số lượng trong kho không đủ (Hiện còn: " + product.getQuantity() + ")");
            return "redirect:/sales";
        }

        // Nghiệp vụ 1: Khấu trừ số lượng tồn kho của sản phẩm
        product.setQuantity(product.getQuantity() - quantity);
        productRepository.save(product);

        // Nghiệp vụ 2: Tạo hóa đơn mới (Order)
        Order order = new Order();
        order.setCustomerName(customerName);
        order.setOrderDate(LocalDateTime.now());
        double total = product.getPrice() * quantity;
        order.setTotalPrice(total);

        // Nghiệp vụ 3: Tạo chi tiết hóa đơn (OrderItem)
        OrderItem item = new OrderItem();
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setPrice(product.getPrice());

        List<OrderItem> items = new ArrayList<>();
        items.add(item);
        order.setItems(items);

        // Lưu toàn bộ thông tin đơn hàng vào Database MySQL
        orderRepository.save(order);

        // NÂNG CAO (Tính năng Lập trình mạng TCP Socket): Phát tín hiệu log hóa đơn ra cổng mạng
        sendSocketNotification(customerName, product.getName(), quantity, total);

        redirectAttributes.addFlashAttribute("success", "Thanh toán thành công! Đơn hàng đã được lưu và cập nhật lại kho.");
        return "redirect:/sales";
    }

    // Hàm phụ trách kết nối TCP Socket Client phát tín hiệu ngầm
    private void sendSocketNotification(String customer, String prodName, int qty, double total) {
        // Chạy trong một Thread riêng để nếu không kết nối được server Socket cũng không làm treo trang web
        new Thread(() -> {
            try (Socket socket = new Socket("localhost", 12345); // Gửi tới cổng mạng 12345
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
                out.println(String.format("[SOCKET LOG] Đơn mới: Khách %s mua %d cái %s. Tổng: %,.0f VND",
                        customer, qty, prodName, total));
            } catch (Exception e) {
                // Nếu chưa bật Server Socket nhận dữ liệu thì log nhẹ ra màn hình Console IntelliJ
                System.out.println(">> [TCP Socket] Tín hiệu đã phát nhưng chưa bật Server nhận (Không ảnh hưởng đến hệ thống).");
            }
        }).start();
    }
}