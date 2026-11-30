package com.vti.ordertracking.service.impl;

import com.vti.ordertracking.dto.response.ProductDetailResponse;
import com.vti.ordertracking.dto.response.VariantResponse;
import com.vti.ordertracking.entity.Category;
import com.vti.ordertracking.entity.Inventory;
import com.vti.ordertracking.entity.Product;
import com.vti.ordertracking.entity.ProductVariant;
import com.vti.ordertracking.exception.BusinessException;
import com.vti.ordertracking.exception.ErrorCode;
import com.vti.ordertracking.mapper.CatalogMapper;
import com.vti.ordertracking.repository.InventoryRepository;
import com.vti.ordertracking.repository.ProductRepository;
import com.vti.ordertracking.repository.ProductVariantRepository;
import com.vti.ordertracking.service.ProductService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProductServiceImpl implements ProductService {

    ProductRepository productRepository;
    CatalogMapper mapper;
    ProductVariantRepository variantRepository;
    InventoryRepository inventoryRepository;

    @Override
    public ProductDetailResponse getPublicDetail(String productId) {
        Product product = productRepository.findWithDetailsById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
        List<ProductVariant> variants = variantRepository.findByProductIdOrderByCreatedAtAscIdAsc(productId)
                .stream()
                .filter(ProductVariant::isActive).toList();
        // sản phẩm không còn biến thể nào đang bán thì coi như không tồn tại
        if (variants.isEmpty()) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        Map<String, Inventory> inventories = inventoriesOf(variants);

        List<VariantResponse> variantResponses = variants.stream()
                .map(v -> mapper.toVariant(v, inventories.get(v.getId()))).toList();
        BigDecimal from = variants.stream().map(ProductVariant::effectivePrice).min(Comparator.naturalOrder()).orElse(null);
        BigDecimal to = variants.stream().map(ProductVariant::effectivePrice).max(Comparator.naturalOrder()).orElse(null);
        boolean inStock = variantResponses.stream().anyMatch(v -> v.availableQuantity() > 0);

        Category category = product.getCategory();
        return new ProductDetailResponse(
                product.getId(), product.getName(), product.getDescription(), product.getBrand(),
                category == null ? null : category.getId(), category == null ? null : category.getName(),
                product.getSeller().getId(), product.getSeller().getFullName(),
                from, to, inStock, variantResponses, product.getCreatedAt());
    }

    private Map<String, Inventory> inventoriesOf(Collection<ProductVariant> variants) {
        if (variants.isEmpty()) {
            return Map.of();
        }
        List<String> ids = variants.stream().map(ProductVariant::getId).toList();
        return inventoryRepository.findByVariantIds(ids).stream()
                .collect(Collectors.toMap(i -> i.getVariant().getId(), Function.identity()));
    }
}
