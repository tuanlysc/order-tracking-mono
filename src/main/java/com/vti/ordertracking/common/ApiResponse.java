package com.vti.ordertracking.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.vti.ordertracking.exception.ErrorCode;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        List<FieldError> errors,
        OffsetDateTime timestamp) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String SUCCESS_CODE = "SUCCESS";
    private static final String DEFAULT_MESSAGE = "Thành công";

    public record FieldError(String field, String message) {
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, SUCCESS_CODE, DEFAULT_MESSAGE, data, null, now());
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, SUCCESS_CODE, message, data, null, now());
    }

    public static ApiResponse<Void> okMessage(String message) {
        return new ApiResponse<>(true, SUCCESS_CODE, message, null, null, now());
    }

    public static ApiResponse<Void> error(ErrorCode errorCode) {
        return error(errorCode, errorCode.getMessage());
    }

    public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(false, errorCode.name(), message, null, null, now());
    }

    public static ApiResponse<Void> validationError(List<FieldError> errors) {
        return new ApiResponse<>(false, ErrorCode.VALIDATION_ERROR.name(),
                ErrorCode.VALIDATION_ERROR.getMessage(), null, errors, now());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZONE);
    }
}
