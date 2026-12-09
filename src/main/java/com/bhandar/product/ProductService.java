package com.bhandar.product;

import com.bhandar.user.SessionUser;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {
    private final ProductRepository products;
    private final JdbcTemplate jdbc;

    public ProductService(ProductRepository products, JdbcTemplate jdbc) {
        this.products = products;
        this.jdbc = jdbc;
    }

    public List<Product> search(String query, boolean includeInactive) {
        return products.find(query, includeInactive);
    }

    public Product create(ProductRequest request, SessionUser user) {
        requireInventoryAccess(user);
        return products.insert(request);
    }

    public Product update(long id, ProductRequest request, SessionUser user) {
        requireInventoryAccess(user);
        requireProduct(id);
        return products.update(id, request);
    }

    public void deactivate(long id, SessionUser user) {
        requireInventoryAccess(user);
        if (products.deactivate(id) == 0) {
            throw notFound(id);
        }
    }

    @Transactional
    public Product restock(long id, RestockRequest request, SessionUser user) {
        requireInventoryAccess(user);
        var product = products.lock(id);
        var updatedQuantity = product.quantity() + request.quantity();
        products.changeQuantity(id, updatedQuantity);
        jdbc.update("""
                INSERT INTO stock_movements(product_id, user_id, movement_type, quantity, quantity_after, note)
                VALUES (?, ?, 'RESTOCK', ?, ?, ?)
                """, id, user.id(), request.quantity(), updatedQuantity, request.note());
        return products.findById(id).orElseThrow();
    }

    private Product requireProduct(long id) {
        return products.findById(id).orElseThrow(() -> notFound(id));
    }

    private static void requireInventoryAccess(SessionUser user) {
        if (!user.canManageInventory()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager permission required");
        }
    }

    private static ResponseStatusException notFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id);
    }

    public record RestockRequest(int quantity, String note) {
        public RestockRequest {
            if (quantity < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restock quantity must be at least 1");
            }
        }
    }
}