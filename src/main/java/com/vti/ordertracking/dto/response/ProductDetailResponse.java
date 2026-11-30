package com.vti.ordertracking.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProductDetailResponse(
        String id,
        String name,
        String description,
        String brand,
        String categoryId,
        String categoryName,
        String sellerId,
        String shopName,
        BigDecimal priceFrom,
        BigDecimal priceTo,
        boolean inStock,
        List<VariantResponse> variants,
        LocalDateTime createdAt) {
}
