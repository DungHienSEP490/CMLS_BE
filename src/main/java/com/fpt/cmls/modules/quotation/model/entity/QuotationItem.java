package com.fpt.cmls.modules.quotation.model.entity;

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
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;

@Entity
@Table(name = "quotation_items")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuotationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quotation_id", nullable = false)
    private Quotation quotation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_price_id")
    private MaterialPrice materialPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit_snapshot", nullable = false, length = 20)
    private MaterialUnit unitSnapshot;

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 18, scale = 0)
    private BigDecimal unitPriceSnapshot;

    /**
     * PostgreSQL GENERATED ALWAYS AS (ROUND(quantity * unit_price_snapshot, 0)) STORED.
     */
    @Column(name = "line_total", precision = 18, scale = 0, insertable = false, updatable = false)
    private BigDecimal lineTotal;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;
}
