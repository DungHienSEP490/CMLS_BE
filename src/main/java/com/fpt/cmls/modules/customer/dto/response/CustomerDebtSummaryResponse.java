package com.fpt.cmls.modules.customer.dto.response;

import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.repository.CustomerDebtSummaryProjection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDebtSummaryResponse {

    private BigDecimal currentDebt;
    private BigDecimal pendingCodHandoverAmount;
    private BigDecimal openOrdersUndeliveredAmount;
    private BigDecimal totalCreditExposure;
    private BigDecimal creditUtilizationPct;
    private String creditRiskStatus;
    private BigDecimal overdueAmount;
    private Integer maxOverdueDays;
    private Boolean isOverdue;
    private Instant lastPaymentDate;

    public static CustomerDebtSummaryResponse from(CustomerDebtSummaryProjection projection) {
        return CustomerDebtSummaryResponse.builder()
                .currentDebt(nonNull(projection.getCurrentDebt()))
                .pendingCodHandoverAmount(nonNull(projection.getPendingCodHandoverAmount()))
                .openOrdersUndeliveredAmount(nonNull(projection.getOpenOrdersUndeliveredAmount()))
                .totalCreditExposure(nonNull(projection.getTotalCreditExposure()))
                .creditUtilizationPct(nonNull(projection.getCreditUtilizationPct()))
                .creditRiskStatus(projection.getCreditRiskStatus() != null ? projection.getCreditRiskStatus() : "NORMAL")
                .overdueAmount(nonNull(projection.getOverdueAmount()))
                .maxOverdueDays(projection.getMaxOverdueDays() != null ? projection.getMaxOverdueDays() : 0)
                .isOverdue(Boolean.TRUE.equals(projection.getIsOverdue()))
                .lastPaymentDate(projection.getLastPaymentDate())
                .build();
    }

    public static CustomerDebtSummaryResponse fallbackFromCustomer(Customer customer) {
        BigDecimal currentDebt = nonNull(customer.getCurrentDebt());
        BigDecimal creditLimit = nonNull(customer.getCreditLimit());
        String riskStatus = currentDebt.compareTo(BigDecimal.ZERO) > 0 && creditLimit.compareTo(BigDecimal.ZERO) == 0
                ? "EXCEEDED_100"
                : "NORMAL";
        return CustomerDebtSummaryResponse.builder()
                .currentDebt(currentDebt)
                .pendingCodHandoverAmount(BigDecimal.ZERO)
                .openOrdersUndeliveredAmount(BigDecimal.ZERO)
                .totalCreditExposure(currentDebt)
                .creditUtilizationPct(BigDecimal.ZERO)
                .creditRiskStatus(riskStatus)
                .overdueAmount(BigDecimal.ZERO)
                .maxOverdueDays(0)
                .isOverdue(false)
                .lastPaymentDate(null)
                .build();
    }

    private static BigDecimal nonNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
