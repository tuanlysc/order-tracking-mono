package com.vti.ordertracking.entity;

import com.vti.ordertracking.entity.base.BaseEntity;
import com.vti.ordertracking.enums.DiscountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "promotions")
@SQLDelete(sql = "UPDATE promotions SET deleted = true, updated_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class Promotion extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id")
    private User seller;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 10)
    private DiscountType discountType;

    @Column(name = "discount_value", nullable = false, precision = 15, scale = 2)
    private BigDecimal discountValue;

    /** Trần giảm khi loại PERCENT. */
    @Column(name = "max_discount", precision = 15, scale = 2)
    private BigDecimal maxDiscount;

    @Builder.Default
    @Column(name = "min_order_value", nullable = false, precision = 15, scale = 2)
    private BigDecimal minOrderValue = BigDecimal.ZERO;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    /** NULL = không giới hạn lượt dùng. */
    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Builder.Default
    @Column(name = "used_count", nullable = false)
    private int usedCount = 0;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public boolean isAvailable(LocalDateTime now) {
        return active
                && !now.isBefore(startAt)
                && now.isBefore(endAt)
                && (usageLimit == null || usedCount < usageLimit);
    }

    /** Tính số tiền giảm cho giá trị đơn hàng (đã kiểm tra điều kiện tối thiểu). */
    public BigDecimal calculateDiscount(BigDecimal orderValue) {
        if (orderValue.compareTo(minOrderValue) < 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount = switch (discountType) {
            case FIXED -> discountValue;
            case PERCENT -> orderValue.multiply(discountValue)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        };
        if (maxDiscount != null && discount.compareTo(maxDiscount) > 0) {
            discount = maxDiscount;
        }
        // Không giảm quá giá trị đơn
        return discount.min(orderValue);
    }
}
