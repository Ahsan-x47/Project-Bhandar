package com.bhandar.product;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Product(long id, String productCode, String name, String category,
                      BigDecimal purchasePrice, BigDecimal sellingPrice, int quantity,
                      int minimumQuantity, boolean active, OffsetDateTime updatedAt) {}