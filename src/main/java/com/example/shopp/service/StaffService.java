package com.example.shopp.service;

import com.example.shopp.model.Product;
import com.example.shopp.repository.OrderRepository;
import com.example.shopp.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class StaffService {
    @Autowired private OrderRepository orderRepo;
    @Autowired private ProductRepository prodRepo;

    @Async // <--- Tác vụ này sẽ chạy trên một Thread riêng biệt, không làm treo UI
    public void processOrderAsync(Long productId, String staffUsername) {
        // Xử lý logic nặng: Trừ kho, tạo hóa đơn...
        Product p = prodRepo.findById(productId).orElseThrow();
        p.setQuantity(p.getQuantity() - 1);
        prodRepo.save(p);
        System.out.println("Đã trừ kho sản phẩm " + productId + " bởi " + staffUsername);
    }
}