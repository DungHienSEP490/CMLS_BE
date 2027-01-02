package com.fpt.cmls.modules.customer.repository;

import com.fpt.cmls.modules.customer.model.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {

    boolean existsByCustomerCodeIgnoreCase(String customerCode);

    @Query(value = """
            SELECT
                current_debt AS "currentDebt",
                pending_cod_handover_amount AS "pendingCodHandoverAmount",
                open_orders_undelivered_amount AS "openOrdersUndeliveredAmount",
                total_credit_exposure AS "totalCreditExposure",
                credit_utilization_pct AS "creditUtilizationPct",
                credit_risk_status AS "creditRiskStatus",
                overdue_amount AS "overdueAmount",
                max_overdue_days AS "maxOverdueDays",
                is_overdue AS "isOverdue",
                last_payment_date AS "lastPaymentDate"
            FROM v_customer_debt_summary
            WHERE customer_id = :customerId
            """, nativeQuery = true)
    Optional<CustomerDebtSummaryProjection> findDebtSummaryByCustomerId(@Param("customerId") Long customerId);
}
