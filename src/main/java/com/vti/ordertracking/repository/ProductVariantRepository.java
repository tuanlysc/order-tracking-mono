package com.vti.ordertracking.repository;

import com.vti.ordertracking.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, String> {

    List<ProductVariant> findByProductIdOrderByCreatedAtAscIdAsc(String productId);

}
