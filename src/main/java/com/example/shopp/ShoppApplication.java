package com.example.shopp;

import com.example.shopp.model.*;
import com.example.shopp.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDateTime;
import java.util.List;

@SpringBootApplication
@EnableScheduling
public class ShoppApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShoppApplication.class, args);
	}

	@Bean
	public CommandLineRunner dataSeeder(UserRepository userRepo, ProductRepository productRepo,
	                                    OrderRepository orderRepo, PasswordEncoder encoder) {
		return args -> {
			// 1. Tạo User mẫu
			if (userRepo.count() == 0) {
				// Truyền đủ 7 tham số: Thêm thời gian làm việc (VD: "Full-time") vào cuối
				User admin = new User("1L", "a", encoder.encode("123"), "Chủ Cửa Hàng", "ADMIN", null, "Full-time");
				userRepo.save(admin);

				// Staff thì truyền thêm ca làm việc cụ thể
				User staff = new User("101L", "s", encoder.encode("123"), "Nhân Viên A", "STAFF", "1L", "Ca sáng (08:00 - 15:00)");
				userRepo.save(staff);

				System.out.println(">> [SEED] Đã tạo Admin 1 và Staff 101");
			}

			// 2. Tạo Sản phẩm mẫu
			if (productRepo.count() == 0) {
				Product p1 = new Product(null, "iPhone 15 Pro Max", 30000000.0, 50, "Điện thoại", "/uploads/ip15.jpg", "1L", null);
				productRepo.save(p1);
				System.out.println(">> [SEEK] Đã tạo sản phẩm mẫu cho Admin 1");
			}

			// 3. Tạo Hóa đơn mẫu với OrderItems
			if (orderRepo.count() == 0) {
				User staff = userRepo.findById("101L").orElse(null);
				Product product = productRepo.findById(1001L).orElse(null);

				if (staff != null && product != null) {
					// Tạo một item chi tiết đơn hàng
					OrderItem item1 = new OrderItem(null, product, 1, product.getPrice());

					// Tạo đơn hàng (ID để null để hệ thống tự tăng - Auto ID)
					Order order1 = new Order(null, "Khách Hàng A", LocalDateTime.now(), product.getPrice(), null, List.of(item1), staff);

					orderRepo.save(order1);
					System.out.println(">> [SEEK] Đã tạo hóa đơn mẫu với OrderItem!");
				}
			}
		};
	}
}