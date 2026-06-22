package com.example.shopp.service;

import com.example.shopp.model.Order;
import com.example.shopp.model.OrderItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;

@Service
public class InvoiceService {

    @Value("${upload.dir:D:/shopp-uploads/}")
    private String baseDir;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    // Xuất hóa đơn ra file text, trả về đường dẫn file
    public String exportInvoice(Order order) throws IOException {
        String invoiceDir = baseDir + "invoices/";
        Path dirPath = Paths.get(invoiceDir);
        if (!Files.exists(dirPath)) {
            Files.createDirectories(dirPath);
        }

        String fileName = "HoaDon_" + order.getId() + ".txt";
        Path filePath = dirPath.resolve(fileName);

        try (BufferedWriter writer = Files.newBufferedWriter(filePath)) {
            writer.write("========================================");
            writer.newLine();
            writer.write("          HÓA ĐƠN BÁN HÀNG");
            writer.newLine();
            writer.write("            SHOPP STORE");
            writer.newLine();
            writer.write("========================================");
            writer.newLine();
            writer.newLine();

            writer.write("Mã đơn hàng: #" + order.getId());
            writer.newLine();
            writer.write("Ngày lập:    " + (order.getOrderDate() != null ? order.getOrderDate().format(DATE_FMT) : "N/A"));
            writer.newLine();
            writer.write("Khách hàng:  " + order.getCustomerName());
            writer.newLine();
            writer.write("Nhân viên:   " + (order.getStaff() != null ? order.getStaff().getFullName() : "N/A"));
            writer.newLine();
            writer.newLine();

            writer.write("----------------------------------------");
            writer.newLine();
            writer.write(String.format("%-20s %5s %15s", "Sản phẩm", "SL", "Thành tiền"));
            writer.newLine();
            writer.write("----------------------------------------");
            writer.newLine();

            if (order.getItems() != null) {
                for (OrderItem item : order.getItems()) {
                    String name = item.getProduct() != null ? item.getProduct().getName() : "N/A";
                    if (name.length() > 20) name = name.substring(0, 17) + "...";
                    double subtotal = item.getPrice() * item.getQuantity();
                    writer.write(String.format("%-20s %5d %,15.0f", name, item.getQuantity(), subtotal));
                    writer.newLine();
                }
            }

            writer.write("----------------------------------------");
            writer.newLine();
            writer.write(String.format("%-20s %5s %,15.0f", "TỔNG CỘNG:", "", order.getTotalPrice()));
            writer.newLine();
            writer.write("========================================");
            writer.newLine();
            writer.newLine();
            writer.write("Cảm ơn quý khách đã mua hàng!");
            writer.newLine();
        }

        return filePath.toString();
    }
}
