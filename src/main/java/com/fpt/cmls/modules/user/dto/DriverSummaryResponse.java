package com.fpt.cmls.modules.user.dto;

import com.fpt.cmls.modules.fleet.model.entity.Driver;
import com.fpt.cmls.modules.fleet.model.enums.DriverAvailabilityStatus;
import com.fpt.cmls.modules.fleet.model.enums.DriverLicenseClass;

import java.time.LocalDate;

public record DriverSummaryResponse(
        Long id,
        String driverCode,
        String licenseNumber,
        DriverLicenseClass licenseClass,
        LocalDate licenseExpiryDate,
        DriverAvailabilityStatus availabilityStatus,
        String notes
) {
    public static DriverSummaryResponse from(Driver driver) {
        if (driver == null) {
            return null;
        }
        return new DriverSummaryResponse(
                driver.getId(),
                driver.getDriverCode(),
                driver.getLicenseNumber(),
                driver.getLicenseClass(),
                driver.getLicenseExpiryDate(),
                driver.getAvailabilityStatus(),
                driver.getNotes()
        );
    }
}
