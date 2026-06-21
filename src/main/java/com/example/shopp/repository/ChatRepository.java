package com.example.shopp.repository;

import com.example.shopp.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ChatRepository extends JpaRepository<ChatMessage, Long> {

    // Lấy tất cả tin nhắn của cửa hàng (adminGroupId)
    // mà dành cho "ALL" hoặc dành riêng cho "username" của nhân viên đó
    @Query("SELECT c FROM ChatMessage c WHERE c.adminGroupId = :adminId AND (c.receiver = 'ALL' OR c.receiver = :username) ORDER BY c.timestamp ASC")
    List<ChatMessage> findMessagesForUser(@Param("adminId") String adminId, @Param("username") String username);

    // Dành cho Admin: Lấy tất cả tin nhắn trong nhóm quản lý của mình
    List<ChatMessage> findByAdminGroupIdOrderByTimestampAsc(String adminGroupId);
}