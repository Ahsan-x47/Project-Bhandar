package com.bhandar.sale;

import com.bhandar.product.Product;
import com.bhandar.product.ProductRepository;
import com.bhandar.user.SessionUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SaleService {
    private final ProductRepository products;
    private final JdbcTemplate jdbc;

    public SaleService(ProductRepository products, JdbcTemplate jdbc) {
        this.products = products;
        this.jdbc = jdbc;
    }

    @Transactional
    public SaleResult complete(SaleRequest request, SessionUser cashier) {
        var customerName = normalizeOptional(request.customerName());
        var customerPhone = normalizeOptional(request.customerPhone());
        var subtotal = BigDecimal.ZERO;
        var lockedProducts = new java.util.LinkedHashMap<Long, Product>();
        var requestedQuantities = new java.util.LinkedHashMap<Long, Long>();
        for (var item : request.items()) {
            var product = lockedProducts.computeIfAbsent(item.productId(), products::lock);
            if (!product.active()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, product.name() + " is inactive");
            }
            var requestedQuantity = requestedQuantities.merge(item.productId(), (long) item.quantity(), Long::sum);
            if (product.quantity() < requestedQuantity) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        product.name() + " has only " + product.quantity() + " available");
            }
            subtotal = subtotal.add(product.sellingPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        var discountRate = jdbc.query("""
                SELECT percentage FROM discounts
                WHERE active = TRUE AND minimum_amount <= ?
                ORDER BY minimum_amount DESC LIMIT 1
                """, (rs, row) -> rs.getBigDecimal("percentage"), subtotal).stream().findFirst()
                .orElse(BigDecimal.ZERO);
        var discount = subtotal.multiply(discountRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        var total = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        var paid = request.paidAmount() == null ? total : request.paidAmount().setScale(2, RoundingMode.HALF_UP);
        if (paid.compareTo(total) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid amount is less than the bill total");
        }

        var invoice = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        var saleId = jdbc.queryForObject("""
                INSERT INTO sales(invoice_number, cashier_id, customer_name, customer_phone, subtotal, discount_amount,
                    total_amount, paid_amount, change_amount, payment_method)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, invoice, cashier.id(), customerName, customerPhone, subtotal, discount, total,
                paid, paid.subtract(total), request.paymentMethod());

        for (var item : request.items()) {
            var product = lockedProducts.get(item.productId());
            var lineTotal = product.sellingPrice().multiply(BigDecimal.valueOf(item.quantity()));
            jdbc.update("""
                    INSERT INTO sale_items(sale_id, product_id, product_name, quantity, unit_price, line_total)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, saleId, product.id(), product.name(), item.quantity(), product.sellingPrice(), lineTotal);
        }
        for (var entry : requestedQuantities.entrySet()) {
            var product = lockedProducts.get(entry.getKey());
            var quantitySold = Math.toIntExact(entry.getValue());
            var quantityAfter = product.quantity() - quantitySold;
            products.changeQuantity(product.id(), quantityAfter);
            jdbc.update("""
                    INSERT INTO stock_movements(product_id, user_id, movement_type, quantity, quantity_after, reference_id, note)
                    VALUES (?, ?, 'SALE', ?, ?, ?, ?)
                    """, product.id(), cashier.id(), quantitySold, quantityAfter, saleId, invoice);
        }
        return new SaleResult(invoice, customerName, customerPhone, subtotal, discount, total, paid,
                paid.subtract(total), request.paymentMethod(), OffsetDateTime.now());
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        var normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}