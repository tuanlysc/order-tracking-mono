package com.vti.ordertracking.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Trạng thái đơn hàng và luồng chuyển hợp lệ (State Machine).
 *
 * <pre>
 * AWAITING_PAYMENT -> PENDING -> CONFIRMED -> PICKING -> SHIPPING -> DELIVERED
 *                                                          |
 *                                                          v
 *                                                        FAILED -> REATTEMPT -> SHIPPING
 *                                                          |
 *                                                          v
 *                                                      RETURNING -> RETURNED
 * (AWAITING_PAYMENT, PENDING, CONFIRMED có thể -> CANCELLED)
 * </pre>
 *
 * Đơn COD vào thẳng PENDING. Đơn thanh toán online bắt đầu ở AWAITING_PAYMENT,
 * nhận webhook thành công mới chuyển sang PENDING.
 */
public enum OrderStatus {
    AWAITING_PAYMENT,
    PENDING,
    CONFIRMED,
    PICKING,
    SHIPPING,
    DELIVERED,
    FAILED,
    REATTEMPT,
    RETURNING,
    RETURNED,
    CANCELLED;

    /** Các trạng thái được phép chuyển tới từ trạng thái hiện tại. */
    public Set<OrderStatus> allowedNext() {
        return switch (this) {
            case AWAITING_PAYMENT -> EnumSet.of(PENDING, CANCELLED);
            case PENDING -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(PICKING, CANCELLED);
            case PICKING -> EnumSet.of(SHIPPING);
            case SHIPPING -> EnumSet.of(DELIVERED, FAILED);
            case FAILED -> EnumSet.of(REATTEMPT, RETURNING);
            case REATTEMPT -> EnumSet.of(SHIPPING);
            case RETURNING -> EnumSet.of(RETURNED);
            case DELIVERED, RETURNED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus next) {
        return allowedNext().contains(next);
    }

    public boolean isTerminal() {
        return allowedNext().isEmpty();
    }
}
