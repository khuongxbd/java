package com.example.shopp.controller;

import com.example.shopp.model.User;
import com.example.shopp.repository.UserRepository;
import com.example.shopp.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private UserRepository userRepository;

    // Hàm phụ để xác định ID của Admin tối cao quản lý nhóm này
    private String getGroupId(UserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        // Nếu là ADMIN, mã nhóm chính là ID của mình. Nếu là STAFF, mã nhóm là adminId của mình.
        return "ADMIN".equals(user.getRole()) ? user.getId() : user.getAdminId();
    }

    @GetMapping
    public String renderChatRoom(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        model.addAttribute("username", userDetails.getUsername());
        return "shop/chat";
    }

//    @PostMapping("/send")
//    @ResponseBody
//    public void sendMessage(@RequestParam String text, @AuthenticationPrincipal UserDetails userDetails) {
//        String groupId = getGroupId(userDetails);
//        // Gửi kèm thông tin nhóm chat qua Socket
//        chatService.pushToSocket(userDetails.getUsername(), text, groupId);
//    }
//
//    @GetMapping("/sync")
//    @ResponseBody
//    public List<String> synchronizeMessages(@AuthenticationPrincipal UserDetails userDetails) {
//        String groupId = getGroupId(userDetails);
//        // Chỉ lấy các tin nhắn thuộc nhóm của Admin mình phụ thuộc vào
//        return chatService.getMessagesByGroup(groupId);
//    }
}