package com.vti.ordertracking.dto.response;

import java.math.BigDecimal;

public record SellerVariantResponse(
        String id,
        String sku,
        String size,
        String color,
        BigDecimal price,
        BigDecimal salePrice,
        int weightGram,
        String imageUrl,
        boolean active,
        int quantityInStock,
        int quantityReserved,
        int availableQuantity,
        int lowStockThreshold) {
}
