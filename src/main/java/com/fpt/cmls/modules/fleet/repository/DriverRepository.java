package com.fpt.cmls.modules.fleet.repository;

import com.fpt.cmls.modules.fleet.model.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverRepository extends JpaRepository<Driver, Long> {
}
