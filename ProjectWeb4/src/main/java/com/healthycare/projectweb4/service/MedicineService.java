package com.healthycare.projectweb4.service;

import com.healthycare.projectweb4.model.dto.MedicineDTO;
import com.healthycare.projectweb4.model.entity.Medicine;
import com.healthycare.projectweb4.repository.MedicineRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MedicineService {
    @Autowired
    private MedicineRepository medicineRepository;

    public List<Medicine> findAll() {
        return medicineRepository.findAll();
    }

    public Medicine findById(Long id) {
        return medicineRepository.findById(id).orElse(null);
    }

    public Page<Medicine> searchMedicines(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        if (keyword == null || keyword.isBlank()) {
            return medicineRepository.findAll(pageable);
        }
        return medicineRepository.findByNameContainingIgnoreCase(keyword, pageable);
    }

    public void save(MedicineDTO medicineDTO) {
        Medicine medicine = Medicine.builder()
                .name(medicineDTO.getName())
                .price(medicineDTO.getPrice())
                .stockQuantity(medicineDTO.getStockQuantity())
                .build();
        medicineRepository.save(medicine);
    }

    public Medicine update(Long id, MedicineDTO dto) {
        Medicine medicine = medicineRepository.findById(id).orElse(null);
        if (medicine == null) return null;

        medicine.setName(dto.getName());
        medicine.setPrice(dto.getPrice());
        medicine.setStockQuantity(dto.getStockQuantity());
        return medicineRepository.save(medicine);
    }

    public void deleteById(Long id) {
        medicineRepository.deleteById(id);
    }
}
