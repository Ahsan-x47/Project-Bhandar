package com.bhandar.sale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record SaleRequest(@Size(max = 160) String customerName, @Size(max = 40) String customerPhone,
                          @NotEmpty List<@Valid Item> items,
                          @DecimalMin("0.00") BigDecimal paidAmount, @NotNull String paymentMethod) {
    public record Item(long productId, @Min(1) int quantity) {}
}