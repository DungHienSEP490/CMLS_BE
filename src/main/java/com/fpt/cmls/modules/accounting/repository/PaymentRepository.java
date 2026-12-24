package com.fpt.cmls.modules.accounting.repository;

import com.fpt.cmls.modules.accounting.model.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
