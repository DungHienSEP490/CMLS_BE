package com.fpt.cmls.modules.order.model.entity;

import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.entity.CustomerDeliverySite;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import com.fpt.cmls.modules.customer.model.enums.RoadAccessType;
import com.fpt.cmls.modules.order.model.enums.OrderStatus;
import com.fpt.cmls.modules.order.model.enums.PaymentMode;
import com.fpt.cmls.modules.quotation.model.entity.Quotation;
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
import jakarta.persistence.OneToOne;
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
import java.time.LocalDate;

@Entity
@Table(name = "sales_orders")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalesOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_code", nullable = false, unique = true, length = 32)
    private String orderCode;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quotation_id")
    private Quotation quotation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_site_id")
    private CustomerDeliverySite deliverySite;

    @Column(name = "delivery_address_snapshot", nullable = false, columnDefinition = "TEXT")
    private String deliveryAddressSnapshot;

    @Column(name = "delivery_contact_name", length = 120)
    private String deliveryContactName;

    @Column(name = "delivery_contact_phone", length = 20)
    private String deliveryContactPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "road_access_type", nullable = false, length = 24)
    private RoadAccessType roadAccessType;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_tier_snapshot", nullable = false, length = 20)
    private CustomerTier customerTierSnapshot;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", nullable = false, length = 20)
    private PaymentMode paymentMode = PaymentMode.CREDIT_LEDGER;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private OrderStatus status = OrderStatus.NEW;

    @Builder.Default
    @Column(name = "ordered_total_amount", nullable = false, precision = 18, scale = 0)
    private BigDecimal orderedTotalAmount = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "delivered_total_amount", nullable = false, precision = 18, scale = 0)
    private BigDecimal deliveredTotalAmount = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "credit_check_exceeded", nullable = false)
    private Boolean creditCheckExceeded = false;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "closed_reason", columnDefinition = "TEXT")
    private String closedReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "closed_by")
    private User closedBy;

    @Column(name = "closed_at")
    private Instant closedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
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
