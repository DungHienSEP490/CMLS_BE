package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.DriverCashCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DriverCashCollectionRepository extends JpaRepository<DriverCashCollection, Long> {
}
