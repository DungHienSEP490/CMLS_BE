package com.fpt.cmls.modules.accounting.repository;

import com.fpt.cmls.modules.accounting.model.entity.DebtLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DebtLedgerEntryRepository extends JpaRepository<DebtLedgerEntry, Long> {
}
