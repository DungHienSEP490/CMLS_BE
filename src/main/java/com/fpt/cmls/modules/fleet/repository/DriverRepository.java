package com.fpt.cmls.modules.fleet.repository;

import com.fpt.cmls.modules.fleet.model.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long> {

    Optional<Driver> findByUserId(Long userId);

    boolean existsByDriverCodeIgnoreCase(String driverCode);

    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);
}
