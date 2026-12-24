package com.fpt.cmls.modules.accounting.model.entity;

import com.fpt.cmls.modules.accounting.model.enums.AdjustmentReasonCode;
import com.fpt.cmls.modules.accounting.model.enums.LedgerEntryType;
import com.fpt.cmls.modules.accounting.model.enums.LedgerReferenceType;
import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.dispatch.model.entity.DeliveryTrip;
import com.fpt.cmls.modules.order.model.entity.SalesOrder;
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
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "debt_ledger_entries")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DebtLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /**
     * Auto-assigned sequentially per customer by trg_debt_ledger_before_insert when left null on insert.
     */
    @Column(name = "seq_no", updatable = false)
    private Long seqNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 24)
    private LedgerEntryType entryType;

    @Builder.Default
    @Column(name = "debit_amount", nullable = false, precision = 18, scale = 0)
    private BigDecimal debitAmount = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "credit_amount", nullable = false, precision = 18, scale = 0)
    private BigDecimal creditAmount = BigDecimal.ZERO;

    /**
     * Auto-populated/verified by trg_debt_ledger_before_insert when left null on insert.
     */
    @Column(name = "balance_before", precision = 18, scale = 0, updatable = false)
    private BigDecimal balanceBefore;

    /**
     * Auto-calculated by trg_debt_ledger_before_insert.
     */
    @Column(name = "balance_after", precision = 18, scale = 0, updatable = false)
    private BigDecimal balanceAfter;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", nullable = false, length = 24)
    private LedgerReferenceType referenceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_trip_id")
    private DeliveryTrip deliveryTrip;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private SalesOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "related_entry_id")
    private DebtLedgerEntry relatedEntry;

    @Enumerated(EnumType.STRING)
    @Column(name = "adjustment_reason_code", length = 32)
    private AdjustmentReasonCode adjustmentReasonCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "entry_date", nullable = false)
    private Instant entryDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (entryDate == null) {
            entryDate = now;
        }
        if (createdAt == null) {
            createdAt = now;
        }
    }
}
