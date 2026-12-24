package com.fpt.cmls.modules.accounting.repository;

import com.fpt.cmls.modules.accounting.model.entity.AccountingPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountingPeriodRepository extends JpaRepository<AccountingPeriod, Long> {
}
