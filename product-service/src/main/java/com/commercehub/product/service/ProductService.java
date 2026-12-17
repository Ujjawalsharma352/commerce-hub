package com.commercehub.product.service;

import com.commercehub.product.dto.ProductRequest;
import com.commercehub.product.dto.ProductResponse;
import com.commercehub.product.entity.Product;
import com.commercehub.product.exception.DuplicateSkuException;
import com.commercehub.product.exception.ProductNotFoundException;
import com.commercehub.product.mapper.ProductMapper;
import com.commercehub.product.repository.ProductRepository;

import jakarta.persistence.EntityManager;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final EntityManager entityManager;

    // 1. Create Product
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {

        log.info("Creating product with SKU: {}", request.getSku());

        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateSkuException(
                    "Product already exists with SKU: "
                            + request.getSku()
            );
        }

        Product product = productMapper.toEntity(request);

        Product savedProduct = saveProduct(product);

        log.info("Product created with ID: {}", savedProduct.getId());

        return productMapper.toResponse(savedProduct);
    }

    // 2. Get Product By ID
    @Cacheable(value = "products", key = "#id")
    public ProductResponse getProductById(Long id) {

        log.info("Fetching product from database with ID: {}", id);

        return productMapper.toResponse(
                findActiveProduct(id)
        );
    }

    // 3. Get All Active Products
    public Page<ProductResponse> getAllProducts(Pageable pageable) {

        return productRepository
                .findByActiveTrue(pageable)
                .map(productMapper::toResponse);
    }

    // 4. Update Product
    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public ProductResponse updateProduct(
            Long id, ProductRequest request) {

        log.info("Updating product with ID: {}", id);

        Product product = findActiveProduct(id);

        productRepository.findBySku(request.getSku())
                .filter(existingProduct ->
                        !existingProduct.getId().equals(id))
                .ifPresent(existingProduct -> {
                    throw new DuplicateSkuException(
                            "Product already exists with SKU: "
                                    + request.getSku()
                    );
                });

        productMapper.updateEntity(request, product);

        Product updatedProduct = saveProduct(product);

        return productMapper.toResponse(updatedProduct);
    }

    // 5. Soft Delete Product
    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public void deleteProduct(Long id) {

        log.info("Deactivating product with ID: {}", id);

        Product product = findActiveProduct(id);

        product.setActive(false);
    }

    // 6. Get Products By Category
    public Page<ProductResponse> getProductsByCategory(
            String category, Pageable pageable) {

        return productRepository
                .findByCategoryIgnoreCaseAndActiveTrue(
                        category, pageable)
                .map(productMapper::toResponse);
    }

    // 7. Search Products By Name
    public Page<ProductResponse> searchProducts(
            String name, Pageable pageable) {

        return productRepository
                .findByNameContainingIgnoreCaseAndActiveTrue(
                        name, pageable)
                .map(productMapper::toResponse);
    }

    // Common method to find active product
    private Product findActiveProduct(Long id) {

        return productRepository
                .findByIdAndActiveTrue(id)
                .orElseThrow(() ->
                        new ProductNotFoundException(
                                "Product not found with ID: " + id
                        ));
    }

    // Common method to save and refresh product
    private Product saveProduct(Product product) {

        try {
            Product savedProduct =
                    productRepository.saveAndFlush(product);

            entityManager.refresh(savedProduct);

            return savedProduct;

        } catch (DataIntegrityViolationException ex) {

            Throwable cause = ex;

            while (cause != null) {

                if (cause instanceof ConstraintViolationException violation
                        && violation.getSQLException() != null
                        && violation.getSQLException().getErrorCode() == 1062) {

                    throw new DuplicateSkuException(
                            "Product already exists with SKU: "
                                    + product.getSku()
                    );
                }

                cause = cause.getCause();
            }

            throw ex;
        }
    }
}