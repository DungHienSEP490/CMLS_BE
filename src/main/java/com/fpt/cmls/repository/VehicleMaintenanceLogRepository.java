package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.VehicleMaintenanceLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleMaintenanceLogRepository extends JpaRepository<VehicleMaintenanceLog, Long> {
}
