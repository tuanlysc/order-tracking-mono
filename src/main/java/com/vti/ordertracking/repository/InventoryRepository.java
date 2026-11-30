package com.vti.ordertracking.repository;

import com.vti.ordertracking.entity.Inventory;
import com.vti.ordertracking.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface InventoryRepository extends JpaRepository<ProductVariant, String> {

    @Query("select i from Inventory i join fetch i.variant where i.variant.id in :variantIds")
    List<Inventory> findByVariantIds(@Param("variantIds") Collection<String> variantIds);
}
