package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.CustomerCreditLimitHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerCreditLimitHistoryRepository extends JpaRepository<CustomerCreditLimitHistory, Long> {
}
