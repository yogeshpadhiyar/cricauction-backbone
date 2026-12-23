package com.cricauction.modules.ground.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateGroundRequest {

    @NotBlank(message = "Ground name is required")
    @Size(max = 150, message = "Ground name cannot exceed 150 characters")
    private String name;

    @NotBlank(message = "Address is required")
    @Size(max = 255, message = "Address cannot exceed 255 characters")
    private String address;

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City cannot exceed 100 characters")
    private String city;

    private String state;
    private BigDecimal latitude;
    private BigDecimal longitude;

    private List<String> pitchTypes;
    private List<String> facilities;

    private Integer pitchCount;
    private Integer capacity;

    private String contactName;
    private String contactMobile;

    @NotNull(message = "Price per hour is required")
    @PositiveOrZero(message = "Price per hour must be non-negative")
    private BigDecimal pricePerHour;

    private List<String> availableFormats;
    private List<String> photos;
}
