package com.vti.ordertracking.service;

import com.vti.ordertracking.dto.response.ProductDetailResponse;

public interface ProductService {
    ProductDetailResponse getPublicDetail(String productId);
}
