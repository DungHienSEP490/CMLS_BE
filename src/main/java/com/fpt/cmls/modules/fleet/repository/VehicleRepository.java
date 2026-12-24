package com.fpt.cmls.modules.fleet.repository;

import com.fpt.cmls.modules.fleet.model.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
}
