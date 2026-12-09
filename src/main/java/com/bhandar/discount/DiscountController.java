package com.bhandar.discount;

import com.bhandar.auth.AuthController;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/discounts")
public class DiscountController {
    private final JdbcTemplate jdbc;

    public DiscountController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<Map<String, Object>> list(HttpSession session) {
        requireManager(session);
        return jdbc.queryForList("SELECT id, name, minimum_amount, percentage, active FROM discounts ORDER BY minimum_amount");
    }

    @PostMapping
    public void create(@Valid @RequestBody DiscountRequest request, HttpSession session) {
        requireManager(session);
        jdbc.update("INSERT INTO discounts(name, minimum_amount, percentage) VALUES (?, ?, ?)",
                request.name(), request.minimumAmount(), request.percentage());
    }

    private static void requireManager(HttpSession session) {
        if (!AuthController.current(session).canManageInventory()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager permission required");
        }
    }

    public record DiscountRequest(@NotBlank String name, @DecimalMin("0.00") BigDecimal minimumAmount,
                                  @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal percentage) {}
}