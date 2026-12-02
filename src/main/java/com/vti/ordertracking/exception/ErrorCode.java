package com.vti.ordertracking.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    // ---- Lỗi chung ----
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ"),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "Nội dung yêu cầu không đúng định dạng"),
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST, "Tham số không hợp lệ"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Bạn chưa đăng nhập hoặc phiên đăng nhập đã hết hạn"),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tài nguyên"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức HTTP không được hỗ trợ"),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Định dạng nội dung không được hỗ trợ"),
    DATA_CONFLICT(HttpStatus.CONFLICT, "Dữ liệu xung đột với dữ liệu đã có"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Hệ thống đang gặp sự cố, vui lòng thử lại sau"),

    // ---- Auth ----
    AUTH_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng"),
    AUTH_ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa, vui lòng liên hệ quản trị viên"),
    AUTH_INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn, vui lòng đăng nhập lại"),
    AUTH_INVALID_RESET_TOKEN(HttpStatus.BAD_REQUEST, "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn"),
    AUTH_WRONG_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng"),
    AUTH_SAME_PASSWORD(HttpStatus.BAD_REQUEST, "Mật khẩu mới phải khác mật khẩu hiện tại"),
    AUTH_ROLE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "Chỉ được đăng ký tài khoản người mua hoặc người bán"),

    // ---- User ----
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"),
    USER_EMAIL_EXISTED(HttpStatus.CONFLICT, "Email đã được sử dụng"),
    USER_PHONE_EXISTED(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng"),
    USER_CANNOT_LOCK_SELF(HttpStatus.BAD_REQUEST, "Không thể tự khóa tài khoản của chính mình"),

    // ---- Category ----
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"),
    CATEGORY_NAME_EXISTED(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại trong cùng danh mục cha"),
    CATEGORY_INVALID_PARENT(HttpStatus.BAD_REQUEST, "Danh mục cha không hợp lệ"),

    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"),
    VARIANT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy biến thể sản phẩm"),
    SKU_EXISTED(HttpStatus.CONFLICT, "Mã SKU đã được sử dụng"),
    VARIANT_DUPLICATED(HttpStatus.CONFLICT, "Biến thể với cùng kích cỡ và màu sắc đã tồn tại trong sản phẩm"),
    INVALID_SALE_PRICE(HttpStatus.BAD_REQUEST, "Giá khuyến mãi phải lớn hơn 0 và không vượt quá giá gốc"),
    PRODUCT_MUST_HAVE_VARIANT(HttpStatus.BAD_REQUEST, "Sản phẩm phải có ít nhất một biến thể"),
    PRODUCT_HAS_OPEN_ORDERS(HttpStatus.CONFLICT, "Sản phẩm đang có đơn hàng giữ hàng, không thể xóa"),
    INVENTORY_BELOW_RESERVED(HttpStatus.CONFLICT, "Tồn kho không được nhỏ hơn số lượng đang được giữ cho đơn hàng"),

    CART_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"),
    VARIANT_NOT_AVAILABLE(HttpStatus.CONFLICT, "Sản phẩm hiện không được bán"),
    INSUFFICIENT_STOCK(HttpStatus.CONFLICT, "Số lượng vượt quá tồn kho hiện có"),
    ;


    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }
}
