package com.example.shopp.repository;

import com.example.shopp.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    // Lấy ra 50 tin nhắn mới nhất để hiển thị lên màn hình chat, tránh load quá nhiều gây chậm
    List<ChatMessage> findByAdminGroupId(String adminGroupId);

    List<ChatMessage> findByAdminGroupIdAndReceiverInOrderByTimestampAsc(String adminGroupId, List<String> receivers);
}