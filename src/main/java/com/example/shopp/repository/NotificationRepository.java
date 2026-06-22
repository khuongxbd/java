package com.example.shopp.repository;

import com.example.shopp.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByAdminIdOrderByCreatedAtDesc(String adminId);
    List<Notification> findByAdminIdAndReadFalseOrderByCreatedAtDesc(String adminId);
    long countByAdminIdAndReadFalse(String adminId);
}
