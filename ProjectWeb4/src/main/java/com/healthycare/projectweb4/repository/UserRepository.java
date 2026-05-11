package com.healthycare.projectweb4.repository;

import com.healthycare.projectweb4.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    /** CORE-05: Lấy danh sách bác sĩ theo chuyên khoa */
    List<User> findByRoleAndSpecialty(String role, String specialty);

    /** CORE-05: Lấy tất cả bác sĩ */
    List<User> findByRole(String role);
}