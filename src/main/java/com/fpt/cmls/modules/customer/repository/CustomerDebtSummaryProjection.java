package com.fpt.cmls.modules.customer.repository;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Projection mapped directly to PostgreSQL view {@code v_customer_debt_summary}.
 */
public interface CustomerDebtSummaryProjection {

    BigDecimal getCurrentDebt();

    BigDecimal getPendingCodHandoverAmount();

    BigDecimal getOpenOrdersUndeliveredAmount();

    BigDecimal getTotalCreditExposure();

    BigDecimal getCreditUtilizationPct();

    String getCreditRiskStatus();

    BigDecimal getOverdueAmount();

    Integer getMaxOverdueDays();

    Boolean getIsOverdue();

    Instant getLastPaymentDate();
}
