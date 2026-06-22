package com.example.shopp.handler;

import com.example.shopp.model.ChatMessage;
import com.example.shopp.model.User;
import com.example.shopp.repository.ChatRepository;
import com.example.shopp.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final List<WebSocketSession> sessions = new CopyOnWriteArrayList<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private ChatRepository chatRepository;

    @Autowired
    private UserRepository userRepository;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        System.out.println("Thiết bị mới kết nối Socket: " + session.getId());
    }

    // XỬ LÝ NHẬN TIN -> LƯU DATABASE -> PHÁT REAL-TIME CHO CẢ ADMIN & STAFF
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();

        // 1. Đọc dữ liệu JSON an toàn dưới dạng Map để tránh lỗi định dạng Ngày/Tháng của Java
        Map<String, String> data = objectMapper.readValue(payload, Map.class);

        String sender = data.get("sender");
        String receiver = data.get("receiver");
        String content = data.get("content");

        if (content == null || content.trim().isEmpty()) return;

        // 2. Khởi tạo thực thể ChatMessage để lưu trữ vào Database
        ChatMessage chatMsg = new ChatMessage();
        chatMsg.setSender(sender);
        chatMsg.setReceiver(receiver);
        chatMsg.setContent(content);
        chatMsg.setTimestamp(LocalDateTime.now());

        // 3. Tự động xác định adminGroupId để gom nhóm tin nhắn cho đúng cửa hàng
        User senderUser = userRepository.findByUsername(sender).orElse(null);
        if (senderUser != null) {
            // Nếu người gửi là STAFF thì lấy adminId của họ, nếu là ADMIN thì lấy chính id của họ làm GroupID
            String groupId = "ADMIN".equals(senderUser.getRole()) ? senderUser.getId() : senderUser.getAdminId();
            chatMsg.setAdminGroupId(groupId);
        }

        // 4. Tiến hành lưu vào Cơ sở dữ liệu
        chatRepository.save(chatMsg);

        // 5. Đóng gói lại dữ liệu thuần JSON sạch để truyền tải qua mạng
        Map<String, Object> broadcastData = new HashMap<>();
        broadcastData.put("sender", sender);
        broadcastData.put("receiver", receiver);
        broadcastData.put("content", content);
        String jsonResponse = objectMapper.writeValueAsString(broadcastData);

        // 6. Phát tin nhắn Đa luồng (Real-time) tới toàn bộ các Session đang Online (bao gồm cả Admin và Staff)
        for (WebSocketSession webSocketSession : sessions) {
            if (webSocketSession.isOpen()) {
                webSocketSession.sendMessage(new TextMessage(jsonResponse));
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        System.out.println("Thiết bị đã ngắt kết nối Socket: " + session.getId());
    }
}