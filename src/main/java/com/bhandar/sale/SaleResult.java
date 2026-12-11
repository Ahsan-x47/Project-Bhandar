package com.bhandar.sale;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SaleResult(String invoiceNumber, String customerName, String customerPhone,
                         BigDecimal subtotal, BigDecimal discountAmount,
                         BigDecimal totalAmount, BigDecimal paidAmount, BigDecimal changeAmount,
                         String paymentMethod, OffsetDateTime createdAt) {}