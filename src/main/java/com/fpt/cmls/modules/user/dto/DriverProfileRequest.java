package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.fleet.model.enums.DriverLicenseClass;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DriverProfileRequest(
        @NotBlank(message = "Mã tài xế không được để trống")
        @Size(max = 32, message = "Mã tài xế không được vượt quá 32 ký tự")
        String driverCode,

        @NotBlank(message = "Số giấy phép lái xe không được để trống")
        @Size(max = 40, message = "Số giấy phép lái xe không được vượt quá 40 ký tự")
        String licenseNumber,

        @NotNull(message = "Hạng giấy phép lái xe không được để trống")
        DriverLicenseClass licenseClass,

        LocalDate licenseExpiryDate,

        String notes
) {
}
