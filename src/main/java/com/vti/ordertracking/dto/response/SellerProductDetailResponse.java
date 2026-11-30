package com.vti.ordertracking.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record SellerProductDetailResponse(
        String id,
        String name,
        String description,
        String brand,
        String categoryId,
        String categoryName,
        boolean active,
        List<SellerVariantResponse> variants,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
