package com.example.shopp.repository;

import com.example.shopp.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query(value = "SELECT SUM(total_price) FROM orders WHERE DATE(order_date) = :date", nativeQuery = true)
    Double getRevenueByDate(@Param("date") String date);

    @Query(value = "SELECT SUM(total_price) FROM orders WHERE MONTH(order_date) = :month AND YEAR(order_date) = :year", nativeQuery = true)
    Double getRevenueByMonthAndYear(@Param("month") int month, @Param("year") int year);

    List<Order> findByStaffId(String staffId);

    @Query("SELECT o FROM Order o WHERE o.staff.id = :staffId AND o.orderDate BETWEEN :start AND :end")
    List<Order> findByStaffAndDateRange(@Param("staffId") String staffId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    List<Order> findAllByOrderByOrderDateDesc();
}