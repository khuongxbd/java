package com.example.shopp.service;

import com.example.shopp.model.ChatMessage;
import com.example.shopp.repository.ChatMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.io.*;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class ChatService {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12345;
    private PrintWriter out;
    private final List<String> messageHistory = new CopyOnWriteArrayList<>();

//    @Autowired
//    private ChatMessageRepository chatMessageRepository;
//
//    @PostConstruct
//    public void initTCPClient() {
//        // 1. Tải lại toàn bộ lịch sử tin nhắn từ Database MySQL lên bộ nhớ tạm khi vừa bật Web
//        try {
//            List<ChatMessage> oldMessages = chatMessageRepository.findAll();
//            for (ChatMessage msg : oldMessages) {
//                messageHistory.add("[" + msg.getAdminGroupId() + "]__[" + msg.getSender() + "]: " + msg.getContent());
//            }
//        } catch (Exception e) {
//            System.err.println(">> Chưa thể kết nối DB để lấy lịch sử chat: " + e.getMessage());
//        }
//
//        // 2. Giữ ống nối TCP kết nối liên tục với SocketServer
//        new Thread(() -> {
//            try {
//                Thread.sleep(2000);
////                Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
//                this.out = new PrintWriter(socket.getOutputStream(), true);
//
//                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
//                String incomingMessage;
//                while ((incomingMessage = in.readLine()) != null) {
//                    // Nhận được tin nhắn từ SocketServer phát tán về -> kiểm tra và lưu vào danh sách hiển thị
//                    if (!messageHistory.contains(incomingMessage)) {
//                        messageHistory.add(incomingMessage);
//                    }
//                }
//            } catch (Exception e) {
//                System.err.println(">> Lỗi luồng TCP Client: " + e.getMessage());
//            }
//        }).start();
//    }

    // Hàm đẩy tin nhắn từ Web lên SocketServer ĐỒNG THỜI lưu vào MySQL
    // Sửa hàm đẩy dữ liệu qua Socket
//    public void pushToSocket(String sender, String content, String groupId) {
//        // Lưu vào MySQL kèm mã nhóm
//        try {
//            ChatMessage chatMessage = new ChatMessage(sender, content);
//            chatMessage.setAdminGroupId(groupId);
//            chatMessageRepository.save(chatMessage);
//        } catch (Exception e) {}
//
//        // Bắn qua Socket kèm tag nhóm để Server phát tán đúng định dạng
//        if (out != null) {
//            out.println("[" + groupId + "]__[" + sender + "]: " + content);
//        }
//    }
//
//    // Hàm lọc tin nhắn hiển thị riêng cho từng nhóm trên giao diện Web
//    public List<String> getMessagesByGroup(String groupId) {
//        List<String> filteredList = new java.util.ArrayList<>();
//        String prefix = "[" + groupId + "]__";
//        for (String msg : messageHistory) {
//            if (msg.startsWith(prefix)) {
//                // Cắt bỏ phần mã nhóm kỹ thuật [groupId]__ trước khi hiển thị cho người dùng nhìn cho đẹp
//                filteredList.add(msg.replace(prefix, ""));
//            }
//        }
//        return filteredList;
//    }
//
//    public List<String> getAllMessages() {
//        return messageHistory;
//    }
}