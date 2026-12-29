package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.fleet.model.enums.DriverLicenseClass;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DriverProfileRequest(
        @NotBlank(message = "Driver code must not be blank")
        @Size(max = 32, message = "Driver code must not exceed 32 characters")
        String driverCode,

        @NotBlank(message = "License number must not be blank")
        @Size(max = 40, message = "License number must not exceed 40 characters")
        String licenseNumber,

        @NotNull(message = "License class must not be null")
        DriverLicenseClass licenseClass,

        LocalDate licenseExpiryDate,

        String notes
) {
}
