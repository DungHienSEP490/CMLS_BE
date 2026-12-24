package com.fpt.cmls.modules.order.model.entity;

import com.fpt.cmls.modules.order.model.enums.CreditApprovalStatus;
import com.fpt.cmls.modules.user.model.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_approval_requests")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditApprovalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private SalesOrder order;

    @Column(name = "current_debt_snapshot", nullable = false, precision = 18, scale = 0)
    private BigDecimal currentDebtSnapshot;

    @Builder.Default
    @Column(name = "open_orders_amount_snapshot", nullable = false, precision = 18, scale = 0)
    private BigDecimal openOrdersAmountSnapshot = BigDecimal.ZERO;

    @Column(name = "order_amount_snapshot", nullable = false, precision = 18, scale = 0)
    private BigDecimal orderAmountSnapshot;

    /**
     * PostgreSQL GENERATED ALWAYS AS (current_debt_snapshot + open_orders_amount_snapshot + order_amount_snapshot) STORED.
     */
    @Column(name = "projected_debt", precision = 18, scale = 0, insertable = false, updatable = false)
    private BigDecimal projectedDebt;

    @Column(name = "credit_limit_snapshot", nullable = false, precision = 18, scale = 0)
    private BigDecimal creditLimitSnapshot;

    /**
     * PostgreSQL GENERATED ALWAYS AS (GREATEST(projected_debt - credit_limit_snapshot, 0)) STORED.
     */
    @Column(name = "exceeded_amount", precision = 18, scale = 0, insertable = false, updatable = false)
    private BigDecimal exceededAmount;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CreditApprovalStatus status = CreditApprovalStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", nullable = false)
    private User requestedBy;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "decision_reason", columnDefinition = "TEXT")
    private String decisionReason;

    @PrePersist
    protected void onCreate() {
        if (requestedAt == null) {
            requestedAt = Instant.now();
        }
    }
}
