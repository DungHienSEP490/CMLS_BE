package com.fpt.cmls.modules.customer.repository;

import com.fpt.cmls.modules.customer.model.entity.CustomerCreditLimitHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerCreditLimitHistoryRepository extends JpaRepository<CustomerCreditLimitHistory, Long> {
}
