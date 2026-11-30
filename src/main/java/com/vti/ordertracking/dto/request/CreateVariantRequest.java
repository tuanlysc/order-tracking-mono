package com.vti.ordertracking.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateVariantRequest(
        @NotBlank(message = "SKU không được để trống")
        @Size(max = 100, message = "SKU tối đa 100 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "SKU chỉ gồm chữ, số và các ký tự . _ -")
        String sku,

        @Size(max = 50, message = "Kích cỡ tối đa 50 ký tự")
        String size,

        @Size(max = 50, message = "Màu sắc tối đa 50 ký tự")
        String color,

        @NotNull(message = "Giá không được để trống")
        @DecimalMin(value = "0.01", message = "Giá phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Giá tối đa 13 chữ số nguyên và 2 chữ số thập phân")
        BigDecimal price,

        @DecimalMin(value = "0.01", message = "Giá khuyến mãi phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2, message = "Giá khuyến mãi tối đa 13 chữ số nguyên và 2 chữ số thập phân")
        BigDecimal salePrice,

        @NotNull(message = "Khối lượng không được để trống")
        @Min(value = 1, message = "Khối lượng tối thiểu 1 gram")
        Integer weightGram,

        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        String imageUrl,

        @NotNull(message = "Tồn kho ban đầu không được để trống")
        @Min(value = 0, message = "Tồn kho ban đầu không được âm")
        Integer initialStock,

        @Min(value = 0, message = "Ngưỡng cảnh báo không được âm")
        Integer lowStockThreshold) {
}
