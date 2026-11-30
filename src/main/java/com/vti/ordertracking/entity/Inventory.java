package com.vti.ordertracking.entity;

import com.vti.ordertracking.entity.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "inventories")
@SQLDelete(sql = "UPDATE inventories SET deleted = true, updated_at = CURRENT_TIMESTAMP WHERE id = ? AND version = ?")
@SQLRestriction("deleted = false")
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class Inventory extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    /** Tồn kho vật lý. */
    @Builder.Default
    @Column(name = "quantity_in_stock", nullable = false)
    private int quantityInStock = 0;

    /** Đang giữ cho các đơn chưa chốt. */
    @Builder.Default
    @Column(name = "quantity_reserved", nullable = false)
    private int quantityReserved = 0;

    @Builder.Default
    @Column(name = "low_stock_threshold", nullable = false)
    private int lowStockThreshold = 10;

    /** Optimistic lock: 2 người cùng mua món cuối cùng thì 1 người bị ném OptimisticLockException. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public int availableQuantity() {
        return quantityInStock - quantityReserved;
    }

    public boolean isLowStock() {
        return availableQuantity() <= lowStockThreshold;
    }

    /** Giữ hàng cho đơn mới. Ném lỗi nếu không đủ. */
    public void reserve(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        }
        if (availableQuantity() < quantity) {
            throw new IllegalStateException("Sản phẩm đã hết hàng");
        }
        quantityReserved += quantity;
    }

    /** Nhả hàng đã giữ (hủy đơn / hết hạn thanh toán). */
    public void release(int quantity) {
        if (quantity <= 0 || quantity > quantityReserved) {
            throw new IllegalArgumentException("Số lượng nhả không hợp lệ");
        }
        quantityReserved -= quantity;
    }

    /** Chốt đơn: trừ tồn kho thật và bỏ phần đang giữ. */
    public void commit(int quantity) {
        if (quantity <= 0 || quantity > quantityReserved) {
            throw new IllegalArgumentException("Số lượng chốt không hợp lệ");
        }
        quantityReserved -= quantity;
        quantityInStock -= quantity;
    }
}
