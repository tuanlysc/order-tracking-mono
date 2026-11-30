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
@Table(name = "product_variants")
@SQLDelete(sql = "UPDATE product_variants SET deleted = true, updated_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class ProductVariant extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "sku", nullable = false, length = 100)
    private String sku;

    @Column(name = "size", length = 50)
    private String size;

    @Column(name = "color", length = 50)
    private String color;

    /** Giá gốc. */
    @Column(name = "price", nullable = false, precision = 15, scale = 2)
    private BigDecimal price;

    /** Giá khuyến mãi của sản phẩm. NULL = không khuyến mãi. */
    @Column(name = "sale_price", precision = 15, scale = 2)
    private BigDecimal salePrice;

    /** Dùng tính phí vận chuyển. */
    @Builder.Default
    @Column(name = "weight_gram", nullable = false)
    private int weightGram = 0;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /** Giá bán thực tế: ưu tiên giá khuyến mãi nếu có. */
    public BigDecimal effectivePrice() {
        return salePrice != null ? salePrice : price;
    }

    /** Mô tả biến thể để snapshot vào order_items, VD: "Size 42 - Đen". */
    public String variantInfo() {
        if (size != null && color != null) {
            return "Size " + size + " - " + color;
        }
        if (size != null) {
            return "Size " + size;
        }
        return color;
    }
}
