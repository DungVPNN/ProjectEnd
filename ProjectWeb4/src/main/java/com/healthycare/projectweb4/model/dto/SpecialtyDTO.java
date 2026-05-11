package com.healthycare.projectweb4.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpecialtyDTO {
    private Long id;

    @NotBlank(message = "Tên chuyên khoa không được để trống")
    private String name;

    private String description;
}
