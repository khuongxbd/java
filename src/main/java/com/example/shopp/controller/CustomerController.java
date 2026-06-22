package com.example.shopp.controller;

import com.example.shopp.model.Product;
import com.example.shopp.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class CustomerController {

    @Autowired
    private ProductRepository productRepository;

    // Trang chủ công khai — danh sách sản phẩm cho khách
    @GetMapping("/")
    public String homePage(@RequestParam(required = false) String keyword,
                           @RequestParam(required = false) String category,
                           Model model) {
        List<Product> products;
        List<String> categories = productRepository.findAllCategories();

        if (keyword != null && !keyword.trim().isEmpty()) {
            products = productRepository.search(keyword.trim());
            model.addAttribute("keyword", keyword);
        } else if (category != null && !category.trim().isEmpty()) {
            products = productRepository.findByCategory(category.trim());
            model.addAttribute("selectedCategory", category);
        } else {
            products = productRepository.findAll();
        }

        model.addAttribute("products", products);
        model.addAttribute("categories", categories);
        return "customer/index";
    }

    // Chi tiết sản phẩm
    @GetMapping("/products/{id}")
    public String productDetail(@PathVariable Long id, Model model) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));
        model.addAttribute("product", product);

        // Gợi ý sản phẩm cùng category
        if (product.getCategory() != null) {
            List<Product> related = productRepository.findByCategory(product.getCategory());
            related.removeIf(p -> p.getId().equals(id));
            model.addAttribute("relatedProducts", related);
        }
        return "customer/detail";
    }

    // Trang giới thiệu
    @GetMapping("/about")
    public String aboutPage() {
        return "about";
    }

    // Trang liên hệ
    @GetMapping("/contact")
    public String contactPage() {
        return "contact";
    }
}
