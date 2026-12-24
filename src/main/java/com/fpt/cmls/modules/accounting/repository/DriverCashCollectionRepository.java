package com.fpt.cmls.modules.accounting.repository;

import com.fpt.cmls.modules.accounting.model.entity.DriverCashCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverCashCollectionRepository extends JpaRepository<DriverCashCollection, Long> {
}
