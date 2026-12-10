package com.bhandar.sale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public record SaleRequest(String customerName, @NotEmpty List<@Valid Item> items,
                          @DecimalMin("0.00") BigDecimal paidAmount, @NotNull String paymentMethod) {
    public record Item(long productId, @Min(1) int quantity) {}
}