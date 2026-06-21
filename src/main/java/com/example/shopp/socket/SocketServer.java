package com.example.shopp.socket;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class SocketServer {
    // Danh sách lưu luồng xuất (OutputStream) của tất cả mọi người đang online để chat với nhau
    private static final List<PrintWriter> clientWriters = new ArrayList<>();

    public static void main(String[] args) {
        int port = 12345;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("==========================================================");
            System.out.println(">> [TCP CHAT SERVER] Tong dai nhan tin noi bo da khoi dong!");
            System.out.println(">> Dang lang nghe ket noi tai cong: " + port);
            System.out.println("==========================================================");

            while (true) {
                // Chấp nhận kết nối liên tục từ các Client (Web App hoặc Terminal)
                Socket clientSocket = serverSocket.accept();
                System.out.println(">> [KẾT NỐI] Có một tài khoản vừa tham gia phòng chat.");

                // Mỗi người vào chat sẽ được cấp một Thread riêng biệt để không làm nghẽn hệ thống
                new Thread(() -> {
                    PrintWriter out = null;
                    try (
                            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()))
                    ) {
                        out = new PrintWriter(clientSocket.getOutputStream(), true);

                        // Đưa luồng ghi của người này vào danh sách tổng để nhận tin nhắn từ người khác
                        synchronized (clientWriters) {
                            clientWriters.add(out);
                        }

                        // VÒNG LẶP VÔ HẠN: Giữ kết nối mở, liên tục lắng nghe tin nhắn chat từ người này
                        String incomingMessage;
                        while ((incomingMessage = in.readLine()) != null) {
                            System.out.println("[SERVER CHAT LOG]: " + incomingMessage);

                            // CHỨC NĂNG PHÁT TÁN (BROADCAST): Gửi tin nhắn này cho TẤT CẢ mọi người đang online
                            broadcast(incomingMessage);
                        }
                    } catch (Exception e) {
                        // Xử lý khi client ngắt kết nối đột ngột
                    } finally {
                        // Khi người này thoát (đóng tab/đăng xuất), xóa họ khỏi danh sách chat
                        if (out != null) {
                            synchronized (clientWriters) {
                                clientWriters.remove(out);
                            }
                        }
                        System.out.println(">> [THOÁT] Một tài khoản đã rời phòng chat.");
                    }
                }).start();
            }
        } catch (Exception e) {
            System.err.println(">> Khởi động Server Socket thất bại: " + e.getMessage());
        }
    }

    // Hàm duyệt qua toàn bộ danh sách để đồng bộ tin nhắn cho tất cả các máy cùng lúc
    private static void broadcast(String msg) {
        synchronized (clientWriters) {
            for (PrintWriter writer : clientWriters) {
                writer.println(msg);
            }
        }
    }
}