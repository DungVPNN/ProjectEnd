package com.healthycare.projectweb4.config;

import com.healthycare.projectweb4.model.entity.*;
import com.healthycare.projectweb4.repository.*;
import com.healthycare.projectweb4.util.PasswordUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner initData(UserRepository userRepo,
                               MedicineRepository medicineRepo,
                               AppointmentRepository appointmentRepo,
                               MedicalRecordRepository recordRepo,
                               PrescriptionItemRepository prescriptionRepo,
                               SpecialtyRepository specialtyRepo) {
        return args -> {
            // Seed Specialties
            if (specialtyRepo.count() == 0) {
                specialtyRepo.save(Specialty.builder().name("Nội khoa").build());
                specialtyRepo.save(Specialty.builder().name("Ngoại khoa").build());
                specialtyRepo.save(Specialty.builder().name("Nhi khoa").build());
            }

            // Seed Users
            if (userRepo.count() == 0) {
                User admin = User.builder()
                        .name("Admin")
                        .email("admin@gmail.com")
                        .password(PasswordUtil.hash("12345678"))
                        .role("admin")
                        .build();
                userRepo.save(admin);

                User doctor = User.builder()
                        .name("Đỗ Văn Minh")
                        .email("doctor@gmail.com")
                        .password(PasswordUtil.hash("12345678"))
                        .role("doctor")
                        .specialty("Nội khoa")
                        .build();
                userRepo.save(doctor);

                User patient = User.builder()
                        .name("Nguyễn Thị Hương")
                        .email("patient@gmail.com")
                        .password(PasswordUtil.hash("12345678"))
                        .role("patient")
                        .phone("0123456789")
                        .build();
                userRepo.save(patient);
            }

            // Seed Medicines
            if (medicineRepo.count() == 0) {
                medicineRepo.save(Medicine.builder()
                        .name("Paracetamol")
                        .price(BigDecimal.valueOf(500))
                        .stockQuantity(1000)
                        .build());

                medicineRepo.save(Medicine.builder()
                        .name("Amoxicillin")
                        .price(BigDecimal.valueOf(2000))
                        .stockQuantity(500)
                        .build());

                medicineRepo.save(Medicine.builder()
                        .name("Vitamin C")
                        .price(BigDecimal.valueOf(300))
                        .stockQuantity(2000)
                        .build());

                medicineRepo.save(Medicine.builder()
                        .name("Ibuprofen")
                        .price(BigDecimal.valueOf(800))
                        .stockQuantity(800)
                        .build());
            }

            // Seed Appointment
            if (appointmentRepo.count() == 0) {
                Appointment appt = Appointment.builder()
                        .startAt(LocalDateTime.now().plusDays(1))
                        .endAt(LocalDateTime.now().plusDays(1).plusHours(1))
                        .reason("Khám tổng quát")
                        .status("scheduled")
                        .doctor(userRepo.findByEmail("doctor@gmail.com").orElse(null))
                        .patient(userRepo.findByEmail("patient@gmail.com").orElse(null))
                        .build();
                appointmentRepo.save(appt);
            }

            // Seed MedicalRecord
            if (recordRepo.count() == 0) {
                Appointment appt = appointmentRepo.findAll().get(0);
                MedicalRecord record = MedicalRecord.builder()
                        .appointment(appt)
                        .doctor(appt.getDoctor())
                        .diagnosis("Cảm cúm")
                        .build();
                recordRepo.save(record);
            }

            // Seed PrescriptionItem
            if (prescriptionRepo.count() == 0) {
                MedicalRecord record = recordRepo.findAll().get(0);
                Medicine med = medicineRepo.findAll().get(0);
                PrescriptionItem item = PrescriptionItem.builder()
                        .medicalRecord(record)
                        .medicine(med)
                        .quantity(10)
                        .dosage("Uống sau ăn, ngày 2 lần")
                        .build();
                prescriptionRepo.save(item);
            }
        };
    }
}
