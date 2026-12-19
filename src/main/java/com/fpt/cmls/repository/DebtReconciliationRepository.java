package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.DebtReconciliation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DebtReconciliationRepository extends JpaRepository<DebtReconciliation, Long> {
}
