package com.healthycare.projectweb4.repository;

import com.healthycare.projectweb4.model.entity.Medicine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicineRepository extends JpaRepository<Medicine,Long> {
    Page<Medicine> findByNameContainingIgnoreCase(String keyword, Pageable pageable);
}
