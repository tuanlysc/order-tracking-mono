package com.vti.ordertracking.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductSummaryResponse(
        String id,
        String name,
        String brand,
        String categoryId,
        String categoryName,
        String sellerId,
        String shopName,
        String imageUrl,
        BigDecimal priceFrom,
        BigDecimal priceTo,
        boolean inStock,
        boolean active,
        LocalDateTime createdAt) {
}
