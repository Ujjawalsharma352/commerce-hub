package com.commercehub.product.repository;

import com.commercehub.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

@Repository
public interface ProductRepository
        extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    Optional<Product> findBySku(String sku);

    Optional<Product> findByIdAndActiveTrue(Long id);

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> findByCategoryIgnoreCaseAndActiveTrue(
            String category, Pageable pageable);

    Page<Product> findByNameContainingIgnoreCaseAndActiveTrue(
            String name, Pageable pageable);
}