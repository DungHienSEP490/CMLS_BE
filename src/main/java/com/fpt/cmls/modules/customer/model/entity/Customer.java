package com.fpt.cmls.modules.customer.model.entity;

import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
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
import jakarta.persistence.PreUpdate;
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
@Table(name = "customers")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_code", nullable = false, unique = true, length = 32)
    private String customerCode;

    @Column(name = "name", nullable = false, length = 180)
    private String name;

    @Column(name = "company_name", length = 200)
    private String companyName;

    @Column(name = "tax_code", length = 32)
    private String taxCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "tier", nullable = false, length = 20)
    private CustomerTier tier;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "contact_person", length = 120)
    private String contactPerson;

    @Column(name = "billing_address", columnDefinition = "TEXT")
    private String billingAddress;

    @Builder.Default
    @Column(name = "credit_limit", nullable = false, precision = 18, scale = 0)
    private BigDecimal creditLimit = BigDecimal.ZERO;

    /**
     * Derived strictly from debt_ledger_entries via DB trigger (trg_debt_ledger_after_insert).
     * Marked insertable=false, updatable=false to avoid triggering trg_customers_guard_debt.
     */
    @Column(name = "current_debt", nullable = false, precision = 18, scale = 0, insertable = false, updatable = false)
    private BigDecimal currentDebt;

    @Builder.Default
    @Column(name = "payment_term_days", nullable = false)
    private Integer paymentTermDays = 30;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CustomerStatus status = CustomerStatus.ACTIVE;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
