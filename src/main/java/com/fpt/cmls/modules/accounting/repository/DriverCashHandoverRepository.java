package com.fpt.cmls.modules.accounting.repository;

import com.fpt.cmls.modules.accounting.model.entity.DriverCashHandover;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverCashHandoverRepository extends JpaRepository<DriverCashHandover, Long> {
}
