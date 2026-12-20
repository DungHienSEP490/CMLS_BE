package com.fpt.cmls.repository;

import com.fpt.cmls.model.entity.CreditApprovalRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CreditApprovalRequestRepository extends JpaRepository<CreditApprovalRequest, Long> {
}
