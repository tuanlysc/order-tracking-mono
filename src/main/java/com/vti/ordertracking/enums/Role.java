package com.vti.ordertracking.enums;

/**
 * Vai trò người dùng. Mỗi user đúng 1 role (TODO: nếu cần nhiều role thì tách bảng user_roles).
 */
public enum Role {
    CUSTOMER,
    SELLER,
    SHIPPER,
    WAREHOUSE,
    ADMIN
}
