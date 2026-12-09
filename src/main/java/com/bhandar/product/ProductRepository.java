package com.bhandar.product;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProductRepository {
    private final JdbcTemplate jdbc;

    public ProductRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String SELECT = """
            SELECT id, product_code, name, category, purchase_price, selling_price,
                   quantity, minimum_quantity, active, updated_at
            FROM products
            """;

    public List<Product> find(String query, boolean includeInactive) {
        var term = query == null ? "" : query.trim().toLowerCase();
        return jdbc.query(SELECT + " WHERE (? = '' OR LOWER(name) LIKE ? OR LOWER(product_code) LIKE ? OR LOWER(category) LIKE ?)"
                        + (includeInactive ? "" : " AND active = TRUE") + " ORDER BY name",
                this::map, term, "%" + term + "%", "%" + term + "%", "%" + term + "%");
    }

    public Optional<Product> findById(long id) {
        return jdbc.query(SELECT + " WHERE id = ?", this::map, id).stream().findFirst();
    }

    public Product insert(ProductRequest request) {
        var id = jdbc.queryForObject("""
                INSERT INTO products(product_code, name, category, purchase_price, selling_price, quantity, minimum_quantity)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, request.productCode(), request.name(), request.category(), request.purchasePrice(),
                request.sellingPrice(), request.quantity(), request.minimumQuantity());
        return findById(id).orElseThrow();
    }

    public Product update(long id, ProductRequest request) {
        jdbc.update("""
                UPDATE products SET product_code = ?, name = ?, category = ?, purchase_price = ?, selling_price = ?,
                quantity = ?, minimum_quantity = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?
                """, request.productCode(), request.name(), request.category(), request.purchasePrice(),
                request.sellingPrice(), request.quantity(), request.minimumQuantity(), id);
        return findById(id).orElseThrow();
    }

    public int deactivate(long id) {
        return jdbc.update("UPDATE products SET active = FALSE, updated_at = CURRENT_TIMESTAMP WHERE id = ?", id);
    }

    public Product lock(long id) {
        return jdbc.queryForObject(SELECT + " WHERE id = ? FOR UPDATE", this::map, id);
    }

    public void changeQuantity(long id, int quantity) {
        jdbc.update("UPDATE products SET quantity = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", quantity, id);
    }

    private Product map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Product(rs.getLong("id"), rs.getString("product_code"), rs.getString("name"),
                rs.getString("category"), rs.getBigDecimal("purchase_price"), rs.getBigDecimal("selling_price"),
                rs.getInt("quantity"), rs.getInt("minimum_quantity"), rs.getBoolean("active"),
                rs.getObject("updated_at", java.time.OffsetDateTime.class));
    }
}