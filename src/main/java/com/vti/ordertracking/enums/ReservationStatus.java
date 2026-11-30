package com.vti.ordertracking.enums;

public enum ReservationStatus {
    /** Đang giữ hàng. */
    HELD,
    /** Đã chốt: trừ tồn kho thật. */
    COMMITTED,
    /** Đã nhả: hủy đơn hoặc hết hạn thanh toán. */
    RELEASED
}
