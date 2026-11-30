package com.vti.ordertracking.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record UpdateVariantRequest(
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
        String imageUrl) {
}
