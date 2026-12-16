package com.commercehub.product.service;

import com.commercehub.product.dto.ProductRequest;
import com.commercehub.product.dto.ProductResponse;
import com.commercehub.product.entity.Product;
import com.commercehub.product.exception.DuplicateSkuException;
import com.commercehub.product.exception.ProductNotFoundException;
import com.commercehub.product.mapper.ProductMapper;
import com.commercehub.product.repository.ProductRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private ProductService productService;

    private ProductRequest request;
    private Product product;
    private ProductResponse response;
    private Pageable pageable;

    private static final LocalDateTime TIMESTAMP =
            LocalDateTime.of(2026, 12, 16, 10, 0);

    // Common test data
    @BeforeEach
    void setUp() {

        request = new ProductRequest();
        request.setSku("LAP-001");
        request.setName("Dell Inspiron Laptop");
        request.setDescription("16GB RAM, 512GB SSD");
        request.setPrice(new BigDecimal("55000.00"));
        request.setCategory("Electronics");

        product = new Product();
        product.setId(2L);
        product.setSku(request.getSku());
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setCategory(request.getCategory());
        product.setActive(true);
        product.setCreatedAt(TIMESTAMP);
        product.setUpdatedAt(TIMESTAMP);

        response = new ProductResponse();
        response.setId(product.getId());
        response.setSku(product.getSku());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setPrice(product.getPrice());
        response.setCategory(product.getCategory());
        response.setActive(product.getActive());
        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());

        pageable = PageRequest.of(0, 10);
    }

    // TC-01: Successfully create product
    @Test
    void shouldCreateProductSuccessfully() {

        Product newProduct = new Product();
        newProduct.setSku(request.getSku());

        when(productRepository.existsBySku(request.getSku()))
                .thenReturn(false);

        when(productMapper.toEntity(request))
                .thenReturn(newProduct);

        when(productRepository.saveAndFlush(newProduct))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(response);

        ProductResponse result =
                productService.createProduct(request);

        assertNotNull(result);
        assertEquals(2L, result.getId());
        assertEquals("LAP-001", result.getSku());
        assertEquals("Dell Inspiron Laptop", result.getName());
        assertEquals(new BigDecimal("55000.00"), result.getPrice());
        assertTrue(result.getActive());
        assertNotNull(result.getCreatedAt());
        assertNotNull(result.getUpdatedAt());

        verify(productRepository).existsBySku(request.getSku());
        verify(productMapper).toEntity(request);
        verify(productRepository).saveAndFlush(newProduct);
        verify(entityManager).refresh(product);
        verify(productMapper).toResponse(product);
    }

    // TC-02: Duplicate SKU during creation
    @Test
    void shouldThrowExceptionWhenSkuAlreadyExists() {

        when(productRepository.existsBySku(request.getSku()))
                .thenReturn(true);

        DuplicateSkuException exception = assertThrows(
                DuplicateSkuException.class,
                () -> productService.createProduct(request)
        );

        assertEquals(
                "Product already exists with SKU: LAP-001",
                exception.getMessage()
        );

        verify(productRepository).existsBySku(request.getSku());

        verify(productRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-03: Get existing product by ID
    @Test
    void shouldGetProductByIdSuccessfully() {

        when(productRepository.findByIdAndActiveTrue(2L))
                .thenReturn(Optional.of(product));

        when(productMapper.toResponse(product))
                .thenReturn(response);

        ProductResponse result =
                productService.getProductById(2L);

        assertNotNull(result);
        assertEquals(2L, result.getId());
        assertEquals("LAP-001", result.getSku());
        assertEquals("Dell Inspiron Laptop", result.getName());
        assertTrue(result.getActive());

        verify(productRepository).findByIdAndActiveTrue(2L);
        verify(productMapper).toResponse(product);
        verifyNoInteractions(entityManager);
    }

    // TC-04: Product not found
    @Test
    void shouldThrowExceptionWhenProductNotFound() {

        Long id = 99999L;

        when(productRepository.findByIdAndActiveTrue(id))
                .thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> productService.getProductById(id)
        );

        assertEquals(
                "Product not found with ID: " + id,
                exception.getMessage()
        );

        verify(productRepository).findByIdAndActiveTrue(id);

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-05: Get all products with pagination
    @Test
    void shouldGetAllProductsSuccessfully() {

        Product secondProduct = new Product();
        secondProduct.setId(3L);
        secondProduct.setSku("HP-LAP-001");
        secondProduct.setName("HP Pavilion Laptop");
        secondProduct.setActive(true);

        ProductResponse secondResponse = new ProductResponse();
        secondResponse.setId(3L);
        secondResponse.setSku("HP-LAP-001");
        secondResponse.setName("HP Pavilion Laptop");

        Pageable pageRequest = PageRequest.of(0, 2);

        Page<Product> productPage = new PageImpl<>(
                List.of(product, secondProduct),
                pageRequest,
                5
        );

        when(productRepository.findByActiveTrue(pageRequest))
                .thenReturn(productPage);

        when(productMapper.toResponse(product))
                .thenReturn(response);

        when(productMapper.toResponse(secondProduct))
                .thenReturn(secondResponse);

        Page<ProductResponse> result =
                productService.getAllProducts(pageRequest);

        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        assertEquals(5, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());

        assertEquals("LAP-001",
                result.getContent().get(0).getSku());

        assertEquals("HP-LAP-001",
                result.getContent().get(1).getSku());

        verify(productRepository).findByActiveTrue(pageRequest);
        verify(productMapper).toResponse(product);
        verify(productMapper).toResponse(secondProduct);
    }

    // TC-06: Get all products - empty result
    @Test
    void shouldReturnEmptyPageWhenNoProductsExist() {

        when(productRepository.findByActiveTrue(pageable))
                .thenReturn(Page.empty(pageable));

        Page<ProductResponse> result =
                productService.getAllProducts(pageable);

        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());
        assertEquals(0, result.getTotalPages());

        verify(productRepository).findByActiveTrue(pageable);

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-07: Successfully update product
    @Test
    void shouldUpdateProductSuccessfully() {

        Long id = 2L;

        request.setPrice(new BigDecimal("50000.00"));

        LocalDateTime updatedTime = TIMESTAMP.plusHours(2);

        when(productRepository.findByIdAndActiveTrue(id))
                .thenReturn(Optional.of(product));

        when(productRepository.findBySku(request.getSku()))
                .thenReturn(Optional.of(product));

        doAnswer(invocation -> {
            product.setPrice(request.getPrice());
            return null;
        }).when(productMapper).updateEntity(request, product);

        when(productRepository.saveAndFlush(product))
                .thenReturn(product);

        doAnswer(invocation -> {
            product.setUpdatedAt(updatedTime);
            return null;
        }).when(entityManager).refresh(product);

        when(productMapper.toResponse(product))
                .thenAnswer(invocation -> {
                    response.setPrice(product.getPrice());
                    response.setUpdatedAt(product.getUpdatedAt());
                    return response;
                });

        ProductResponse result =
                productService.updateProduct(id, request);

        assertNotNull(result);
        assertEquals(id, result.getId());
        assertEquals("LAP-001", result.getSku());
        assertEquals(new BigDecimal("50000.00"), result.getPrice());
        assertEquals(TIMESTAMP, result.getCreatedAt());
        assertEquals(updatedTime, result.getUpdatedAt());

        verify(productRepository).findByIdAndActiveTrue(id);
        verify(productRepository).findBySku(request.getSku());
        verify(productMapper).updateEntity(request, product);
        verify(productRepository).saveAndFlush(product);
        verify(entityManager).refresh(product);
        verify(productMapper).toResponse(product);
    }

    // TC-08: Duplicate SKU during update
    @Test
    void shouldThrowExceptionWhenUpdatingWithDuplicateSku() {

        Long id = 2L;

        request.setSku("HP-LAP-001");

        Product anotherProduct = new Product();
        anotherProduct.setId(3L);
        anotherProduct.setSku("HP-LAP-001");

        when(productRepository.findByIdAndActiveTrue(id))
                .thenReturn(Optional.of(product));

        when(productRepository.findBySku(request.getSku()))
                .thenReturn(Optional.of(anotherProduct));

        DuplicateSkuException exception = assertThrows(
                DuplicateSkuException.class,
                () -> productService.updateProduct(id, request)
        );

        assertEquals(
                "Product already exists with SKU: HP-LAP-001",
                exception.getMessage()
        );

        assertEquals("LAP-001", product.getSku());
        assertEquals(new BigDecimal("55000.00"), product.getPrice());

        verify(productRepository).findByIdAndActiveTrue(id);
        verify(productRepository).findBySku(request.getSku());

        verify(productRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-09: Update nonexistent product
    @Test
    void shouldThrowExceptionWhenUpdatingNonexistentProduct() {

        Long id = 99999L;

        when(productRepository.findByIdAndActiveTrue(id))
                .thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> productService.updateProduct(id, request)
        );

        assertEquals(
                "Product not found with ID: " + id,
                exception.getMessage()
        );

        verify(productRepository).findByIdAndActiveTrue(id);

        verify(productRepository, never())
                .saveAndFlush(any());

        verify(productRepository, never())
                .findBySku(anyString());

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-10: Successfully soft delete product
    @Test
    void shouldSoftDeleteProductSuccessfully() {

        Long id = 2L;

        when(productRepository.findByIdAndActiveTrue(id))
                .thenReturn(Optional.of(product));

        productService.deleteProduct(id);

        assertFalse(product.getActive());
        assertEquals(id, product.getId());
        assertEquals("LAP-001", product.getSku());

        verify(productRepository).findByIdAndActiveTrue(id);

        verify(productRepository, never())
                .deleteById(anyLong());

        verify(productRepository, never())
                .delete(any(Product.class));

        verify(productRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-11: Delete nonexistent or inactive product
    @Test
    void shouldThrowExceptionWhenDeletingNonexistentProduct() {

        Long id = 99999L;

        when(productRepository.findByIdAndActiveTrue(id))
                .thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> productService.deleteProduct(id)
        );

        assertEquals(
                "Product not found with ID: " + id,
                exception.getMessage()
        );

        verify(productRepository).findByIdAndActiveTrue(id);

        verify(productRepository, never())
                .deleteById(anyLong());

        verify(productRepository, never())
                .delete(any(Product.class));

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-12: Get products by category
    @Test
    void shouldGetProductsByCategorySuccessfully() {

        String category = "Electronics";

        Page<Product> productPage = new PageImpl<>(
                List.of(product),
                pageable,
                1
        );

        when(productRepository
                .findByCategoryIgnoreCaseAndActiveTrue(
                        category, pageable))
                .thenReturn(productPage);

        when(productMapper.toResponse(product))
                .thenReturn(response);

        Page<ProductResponse> result =
                productService.getProductsByCategory(
                        category, pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        assertEquals(
                "Electronics",
                result.getContent().get(0).getCategory()
        );

        verify(productRepository)
                .findByCategoryIgnoreCaseAndActiveTrue(
                        category, pageable);

        verify(productMapper).toResponse(product);
    }

    // TC-13: Category filtering - empty result
    @Test
    void shouldReturnEmptyPageWhenCategoryNotFound() {

        String category = "Clothing";

        when(productRepository
                .findByCategoryIgnoreCaseAndActiveTrue(
                        category, pageable))
                .thenReturn(Page.empty(pageable));

        Page<ProductResponse> result =
                productService.getProductsByCategory(
                        category, pageable);

        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());

        verify(productRepository)
                .findByCategoryIgnoreCaseAndActiveTrue(
                        category, pageable);

        verifyNoInteractions(productMapper, entityManager);
    }

    // TC-14: Search products by name
    @Test
    void shouldSearchProductsSuccessfully() {

        String name = "laptop";

        Page<Product> productPage = new PageImpl<>(
                List.of(product),
                pageable,
                1
        );

        when(productRepository
                .findByNameContainingIgnoreCaseAndActiveTrue(
                        name, pageable))
                .thenReturn(productPage);

        when(productMapper.toResponse(product))
                .thenReturn(response);

        Page<ProductResponse> result =
                productService.searchProducts(name, pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                "Dell Inspiron Laptop",
                result.getContent().get(0).getName()
        );

        verify(productRepository)
                .findByNameContainingIgnoreCaseAndActiveTrue(
                        name, pageable);

        verify(productMapper).toResponse(product);
    }

    // TC-15: Product search - empty result
    @Test
    void shouldReturnEmptyPageWhenSearchHasNoMatches() {

        String name = "Samsung";

        when(productRepository
                .findByNameContainingIgnoreCaseAndActiveTrue(
                        name, pageable))
                .thenReturn(Page.empty(pageable));

        Page<ProductResponse> result =
                productService.searchProducts(name, pageable);

        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());

        verify(productRepository)
                .findByNameContainingIgnoreCaseAndActiveTrue(
                        name, pageable);

        verifyNoInteractions(productMapper, entityManager);
    }
}