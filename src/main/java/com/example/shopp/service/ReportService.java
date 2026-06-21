package com.example.shopp.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ReportService {

    @Autowired
    private ExportService exportService;

    // Kích hoạt Multithreading bằng cách tạo Thread mới xử lý tác vụ nặng
    public void generateReportAsync(String fileName) {
        Thread reportThread = new Thread(() -> {
            try {
                System.out.println(">> [Multithreading] Luồng phụ " + Thread.currentThread().getName() + " bắt đầu xuất file...");
                exportService.writeReportToFile(fileName);
            } catch (Exception e) {
                System.err.println("Lỗi khi chạy luồng xuất báo cáo: " + e.getMessage());
            }
        });

        // Bắt đầu kích hoạt luồng chạy song song
        reportThread.start();
    }
}