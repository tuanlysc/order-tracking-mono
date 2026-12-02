package com.vti.ordertracking.dto.response;

import java.math.BigDecimal;

public record CartItemResponse(
        String itemId,
        String variantId,
        String productId,
        String productName,
        String sku,
        String variantInfo,
        String imageUrl,
        int quantity,
        BigDecimal originalPrice,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        int availableQuantity,
        String status) {
}
