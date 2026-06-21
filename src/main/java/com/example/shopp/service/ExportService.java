package com.example.shopp.service;

import com.example.shopp.model.Order;
import com.example.shopp.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

@Service
public class ExportService {

    @Autowired
    private OrderRepository orderRepository;

    // Hàm dùng IO Stream để ghi dữ liệu ra file text
    public void writeReportToFile(String fileName) throws IOException, InterruptedException {
        List<Order> orders = orderRepository.findAll();

        // Ghi file vào thư mục gốc của dự án
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            writer.write("==================================================\n");
            writer.write("          BÁO CÁO DOANH THU CỬA HÀNG SHOPP        \n");
            writer.write("==================================================\n\n");

            double totalSystemRevenue = 0;

            for (Order order : orders) {
                writer.write("Mã đơn hàng: " + order.getId() + "\n");
                writer.write("Khách hàng: " + order.getCustomerName() + "\n");
                writer.write("Tổng tiền: " + String.format("%,.0f", order.getTotalPrice()) + " VND\n");
                writer.write("--------------------------------------------------\n");
                totalSystemRevenue += order.getTotalPrice();

                // Giả lập dữ liệu lớn, xử lý mất thời gian (để chứng minh Multithreading có hoạt động)
                Thread.sleep(1000);
            }

            writer.write("\nTỔNG DOANH THU HỆ THỐNG: " + String.format("%,.0f", totalSystemRevenue) + " VND\n");
            System.out.println(">> [IO Stream] Đã ghi xong file: " + fileName);
        }
    }
}