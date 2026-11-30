package com.vti.ordertracking.mapper;

import com.vti.ordertracking.dto.response.InventoryResponse;
import com.vti.ordertracking.dto.response.SellerVariantResponse;
import com.vti.ordertracking.dto.response.VariantResponse;
import com.vti.ordertracking.entity.Inventory;
import com.vti.ordertracking.entity.Product;
import com.vti.ordertracking.entity.ProductVariant;
import org.springframework.stereotype.Component;

@Component
public class CatalogMapper {

    public static final String STATUS_AVAILABLE = "AVAILABLE";
    public static final String STATUS_OUT_OF_STOCK = "OUT_OF_STOCK";

    public VariantResponse toVariant(ProductVariant v, Inventory inventory) {
        int available = inventory == null ? 0 : Math.max(0, inventory.availableQuantity());
        return new VariantResponse(
                v.getId(), v.getSku(), v.getSize(), v.getColor(),
                v.getPrice(), v.effectivePrice(), v.getWeightGram(), v.getImageUrl(),
                available, available > 0 ? STATUS_AVAILABLE : STATUS_OUT_OF_STOCK);
    }

    public SellerVariantResponse toSellerVariant(ProductVariant v, Inventory inventory) {
        int inStock = inventory == null ? 0 : inventory.getQuantityInStock();
        int reserved = inventory == null ? 0 : inventory.getQuantityReserved();
        int threshold = inventory == null ? 0 : inventory.getLowStockThreshold();
        return new SellerVariantResponse(
                v.getId(), v.getSku(), v.getSize(), v.getColor(),
                v.getPrice(), v.getSalePrice(), v.getWeightGram(), v.getImageUrl(), v.isActive(),
                inStock, reserved, inStock - reserved, threshold);
    }

    public InventoryResponse toInventory(Inventory i) {
        ProductVariant v = i.getVariant();
        Product p = v.getProduct();
        return new InventoryResponse(
                v.getId(), p.getId(), p.getName(), v.getSku(), v.variantInfo(),
                i.getQuantityInStock(), i.getQuantityReserved(), i.availableQuantity(),
                i.getLowStockThreshold(), i.isLowStock());
    }
}
