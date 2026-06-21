package com.example.shopp.service;

import com.example.shopp.model.Order;
import com.example.shopp.model.OrderItem;
import com.example.shopp.model.Product;
import com.example.shopp.repository.OrderRepository;
import com.example.shopp.repository.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;

    @Transactional
    public void saveOrder(Order order) {
        for (OrderItem item : order.getItems()) {
            Product p = item.getProduct();
            p.setQuantity(p.getQuantity() - item.getQuantity());
            productRepository.save(p);
        }
        orderRepository.save(order);
    }
}