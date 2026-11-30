package com.vti.ordertracking.controller;

import com.vti.ordertracking.common.ApiResponse;
import com.vti.ordertracking.dto.response.ProductDetailResponse;
import com.vti.ordertracking.service.ProductService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProductController {

    ProductService productService;

    @GetMapping("/{id}")
    public ApiResponse<ProductDetailResponse> getById(@PathVariable String id) {
        return ApiResponse.ok(productService.getPublicDetail(id));
    }
}
