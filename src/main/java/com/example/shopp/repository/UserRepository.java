package com.example.shopp.repository;

import com.example.shopp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByUsername(String username);
    List<User> findByAdminId(String adminId);
    List<User> findByRole(String role);
    long countByRoleAndAdminId(String role, String adminId);
}