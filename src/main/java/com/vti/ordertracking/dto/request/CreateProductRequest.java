package com.vti.ordertracking.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateProductRequest(
        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự")
        String name,

        @Size(max = 5000, message = "Mô tả tối đa 5000 ký tự")
        String description,

        @Size(max = 100, message = "Thương hiệu tối đa 100 ký tự")
        String brand,

        @Size(max = 36, message = "categoryId không hợp lệ")
        String categoryId,

        @NotEmpty(message = "Sản phẩm phải có ít nhất một biến thể")
        @Size(max = 50, message = "Mỗi sản phẩm tối đa 50 biến thể")
        List<@Valid CreateVariantRequest> variants) {
}
