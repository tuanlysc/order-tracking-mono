package com.vti.ordertracking.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SetInventoryRequest(
        @NotNull(message = "Số lượng tồn kho không được để trống")
        @Min(value = 0, message = "Số lượng tồn kho không được âm")
        Integer quantityInStock,

        @Min(value = 0, message = "Không được âm")
        Integer lowStockThreshold) {
}
