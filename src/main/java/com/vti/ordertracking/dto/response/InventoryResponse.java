package com.vti.ordertracking.dto.response;

public record InventoryResponse(
        String variantId,
        String productId,
        String productName,
        String sku,
        String variantInfo,
        int quantityInStock,
        int quantityReserved,
        int availableQuantity,
        int lowStockThreshold,
        boolean lowStock) {
}
