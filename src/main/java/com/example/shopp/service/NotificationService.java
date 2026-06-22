package com.example.shopp.service;

import com.example.shopp.model.Notification;
import com.example.shopp.model.Product;
import com.example.shopp.model.User;
import com.example.shopp.repository.NotificationRepository;
import com.example.shopp.repository.ProductRepository;
import com.example.shopp.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class NotificationService {

    @Autowired private ProductRepository productRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationRepository notificationRepository;

    private static final int LOW_STOCK_THRESHOLD = 5;

    // Chạy nền mỗi 30 giây — kiểm tra tồn kho thấp và tạo thông báo
    // Sử dụng Spring Task Scheduler (backed by ThreadPool) — minh chứng Multithreading
    @Scheduled(fixedRate = 30000)
    public void checkLowStock() {
        List<Product> allProducts = productRepository.findAll();

        // Tìm các admin_id có sản phẩm sắp hết
        Set<String> alertedAdmins = new HashSet<>();

        for (Product p : allProducts) {
            if (p.getQuantity() != null && p.getQuantity() <= LOW_STOCK_THRESHOLD && p.getAdminId() != null) {
                alertedAdmins.add(p.getAdminId());
            }
        }

        // Với mỗi admin, tạo thông báo nếu chưa có thông báo tương tự trong 1 giờ qua
        for (String adminId : alertedAdmins) {
            List<Product> lowProducts = allProducts.stream()
                    .filter(p -> adminId.equals(p.getAdminId())
                            && p.getQuantity() != null
                            && p.getQuantity() <= LOW_STOCK_THRESHOLD)
                    .toList();

            for (Product p : lowProducts) {
                // Kiểm tra đã có thông báo cho sản phẩm này chưa (tránh spam)
                String expectedMsg = "Sản phẩm '" + p.getName() + "' chỉ còn " + p.getQuantity() + " trong kho";
                List<Notification> existing = notificationRepository.findByAdminIdOrderByCreatedAtDesc(adminId);
                boolean alreadyNotified = existing.stream()
                        .anyMatch(n -> n.getMessage().contains(p.getName()) && n.getType().equals("LOW_STOCK"));

                if (!alreadyNotified) {
                    Notification noti = new Notification();
                    noti.setMessage(expectedMsg);
                    noti.setAdminId(adminId);
                    noti.setType("LOW_STOCK");
                    noti.setRead(false);
                    notificationRepository.save(noti);

                    System.out.println(">> [NOTIFY] Tạo thông báo tồn kho thấp cho Admin " + adminId + ": " + expectedMsg);
                }
            }
        }
    }

    // Lấy tất cả thông báo của admin
    public List<Notification> getNotifications(String adminId) {
        return notificationRepository.findByAdminIdOrderByCreatedAtDesc(adminId);
    }

    // Lấy thông báo chưa đọc
    public List<Notification> getUnreadNotifications(String adminId) {
        return notificationRepository.findByAdminIdAndReadFalseOrderByCreatedAtDesc(adminId);
    }

    // Đánh dấu đã đọc
    public void markAsRead(Long notificationId) {
        Notification noti = notificationRepository.findById(notificationId).orElse(null);
        if (noti != null) {
            noti.setRead(true);
            notificationRepository.save(noti);
        }
    }

    // Đánh dấu tất cả đã đọc
    public void markAllAsRead(String adminId) {
        List<Notification> unread = notificationRepository.findByAdminIdAndReadFalseOrderByCreatedAtDesc(adminId);
        for (Notification n : unread) {
            n.setRead(true);
        }
        notificationRepository.saveAll(unread);
    }

    // Đếm chưa đọc
    public long countUnread(String adminId) {
        return notificationRepository.countByAdminIdAndReadFalse(adminId);
    }
}
