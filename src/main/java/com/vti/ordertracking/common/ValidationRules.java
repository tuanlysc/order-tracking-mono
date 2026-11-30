package com.vti.ordertracking.common;

public final class ValidationRules {

    private ValidationRules() {
    }

    public static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d)[\\x20-\\x7E]{8,72}$";
    public static final String PASSWORD_MESSAGE = "Mật khẩu phải từ 8 đến 72 ký tự, gồm cả chữ và số";

    public static final String PHONE_REGEX = "^\\+?[0-9]{9,14}$";
    public static final String PHONE_MESSAGE = "Số điện thoại không hợp lệ";
}
