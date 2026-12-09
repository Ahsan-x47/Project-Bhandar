package com.bhandar.product;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ProductRequest(@NotBlank String productCode, @NotBlank String name, @NotBlank String category,
                             @DecimalMin("0.00") BigDecimal purchasePrice,
                             @DecimalMin("0.00") BigDecimal sellingPrice,
                             @Min(0) int quantity, @Min(0) int minimumQuantity) {}