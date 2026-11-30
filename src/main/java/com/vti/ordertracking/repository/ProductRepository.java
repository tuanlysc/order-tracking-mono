package com.vti.ordertracking.repository;

import com.vti.ordertracking.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {

    @EntityGraph(attributePaths = {"seller", "category"})
    Optional<Product> findWithDetailsById(String id);
}
