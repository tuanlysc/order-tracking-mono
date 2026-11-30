package com.vti.ordertracking.entity;

import com.vti.ordertracking.entity.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "order_items")
@SQLDelete(sql = "UPDATE order_items SET deleted = true, updated_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "variant_info", length = 100)
    private String variantInfo;

    @Column(name = "sku", nullable = false, length = 100)
    private String sku;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Builder.Default
    @Column(name = "weight_gram", nullable = false)
    private int weightGram = 0;

    @Column(name = "original_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal originalPrice;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Builder.Default
    @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal lineTotal;

    public static OrderItem snapshotOf(ProductVariant variant, int quantity, BigDecimal discountAmount) {
        BigDecimal unitPrice = variant.effectivePrice();
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity)).subtract(discountAmount);
        return OrderItem.builder()
                .variant(variant)
                .productName(variant.getProduct().getName())
                .variantInfo(variant.variantInfo())
                .sku(variant.getSku())
                .imageUrl(variant.getImageUrl())
                .weightGram(variant.getWeightGram())
                .originalPrice(variant.getPrice())
                .unitPrice(unitPrice)
                .quantity(quantity)
                .discountAmount(discountAmount)
                .lineTotal(lineTotal)
                .build();
    }
}
