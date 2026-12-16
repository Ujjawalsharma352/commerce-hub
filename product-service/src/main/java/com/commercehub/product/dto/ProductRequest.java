package com.commercehub.product.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class ProductRequest {

    @NotBlank(message = "SKU is required")
    @Size(max = 50)
    private String sku;

    @NotBlank(message = "Product name is required")
    @Size(max = 150)
    private String name;

    private String description;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00",
            message = "Price cannot be negative")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

    @NotBlank(message = "Category is required")
    @Size(max = 100)
    private String category;
}