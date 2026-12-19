package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.DebtLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DebtLedgerEntryRepository extends JpaRepository<DebtLedgerEntry, Long> {
}
