package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.DriverCashHandover;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverCashHandoverRepository extends JpaRepository<DriverCashHandover, Long> {
}
