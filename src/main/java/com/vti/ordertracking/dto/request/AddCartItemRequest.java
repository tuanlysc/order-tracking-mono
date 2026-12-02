package com.vti.ordertracking.dto.request;

import jakarta.validation.constraints.*;

public record AddCartItemRequest(
        @NotBlank(message = "variantId không được để trống")
        @Size(max = 36, message = "variantId không hợp lệ")
        String variantId,

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 1, message = "Số lượng tối thiểu là 1")
        @Max(value = 999, message = "Số lượng tối đa là 999")
        Integer quantity) {
}
