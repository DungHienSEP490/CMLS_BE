package com.fpt.cmls.modules.order.model.entity;

import com.fpt.cmls.modules.material.model.entity.Material;
import com.fpt.cmls.modules.material.model.enums.MaterialUnit;
import com.fpt.cmls.modules.pricing.model.entity.MaterialPrice;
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
@Table(name = "sales_order_items")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalesOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private SalesOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_price_id")
    private MaterialPrice materialPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit_snapshot", nullable = false, length = 20)
    private MaterialUnit unitSnapshot;

    @Column(name = "ordered_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal orderedQuantity;

    @Builder.Default
    @Column(name = "scheduled_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal scheduledQuantity = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "delivered_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal deliveredQuantity = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "released_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal releasedQuantity = BigDecimal.ZERO;

    /**
     * PostgreSQL GENERATED ALWAYS AS (ordered_quantity - delivered_quantity - released_quantity) STORED.
     */
    @Column(name = "remaining_quantity", precision = 14, scale = 3, insertable = false, updatable = false)
    private BigDecimal remainingQuantity;

    /**
     * PostgreSQL GENERATED ALWAYS AS (ordered_quantity - scheduled_quantity - delivered_quantity - released_quantity) STORED.
     */
    @Column(name = "unscheduled_quantity", precision = 14, scale = 3, insertable = false, updatable = false)
    private BigDecimal unscheduledQuantity;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 18, scale = 0)
    private BigDecimal unitPriceSnapshot;

    /**
     * PostgreSQL GENERATED ALWAYS AS (ROUND(ordered_quantity * unit_price_snapshot, 0)) STORED.
     */
    @Column(name = "ordered_line_total", precision = 18, scale = 0, insertable = false, updatable = false)
    private BigDecimal orderedLineTotal;

    @Builder.Default
    @Column(name = "delivered_line_total", nullable = false, precision = 18, scale = 0)
    private BigDecimal deliveredLineTotal = BigDecimal.ZERO;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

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
