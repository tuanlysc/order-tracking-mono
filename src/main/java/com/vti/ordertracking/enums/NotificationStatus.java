package com.vti.ordertracking.enums;

public enum NotificationStatus {
    PENDING,
    /** Job đã nhận xử lý, tránh nhiều instance gửi trùng. */
    PROCESSING,
    SENT,
    FAILED
}
