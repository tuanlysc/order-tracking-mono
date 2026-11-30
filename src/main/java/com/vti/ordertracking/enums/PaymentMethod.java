package com.vti.ordertracking.enums;

public enum PaymentMethod {
    COD,
    VNPAY,
    MOMO,
    STRIPE;

    /** Thanh toán online thì phải chờ webhook từ cổng thanh toán. */
    public boolean isOnline() {
        return this != COD;
    }
}
