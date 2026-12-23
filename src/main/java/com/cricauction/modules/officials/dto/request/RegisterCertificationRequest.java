package com.cricauction.modules.officials.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterCertificationRequest {
    @NotBlank(message = "Official type is required (UMPIRE, SCORER)")
    private String officialType;

    @NotBlank(message = "Association name is required")
    private String associationName;

    @NotBlank(message = "Certification level is required (LEVEL_1, LEVEL_2, NATIONAL, etc.)")
    private String certificationLevel;

    @NotBlank(message = "License number is required")
    private String licenseNumber;

    private String city;
}
