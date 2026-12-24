package com.fpt.cmls.modules.quotation.repository;

import com.fpt.cmls.modules.quotation.model.entity.Quotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuotationRepository extends JpaRepository<Quotation, Long> {
}
