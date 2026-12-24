package com.fpt.cmls.modules.quotation.repository;

import com.fpt.cmls.modules.quotation.model.entity.QuotationItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuotationItemRepository extends JpaRepository<QuotationItem, Long> {
}
