package com.vti.ordertracking.dto.response;

import java.math.BigDecimal;

public record VariantResponse(
        String id,
        String sku,
        String size,
        String color,
        BigDecimal originalPrice,
        BigDecimal unitPrice,
        int weightGram,
        String imageUrl,
        int availableQuantity,
        String status) {
}
