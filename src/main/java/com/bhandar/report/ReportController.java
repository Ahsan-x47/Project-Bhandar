package com.bhandar.report;

import com.bhandar.auth.AuthController;
import com.bhandar.user.SessionUser;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final JdbcTemplate jdbc;

    public ReportController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                       HttpSession session) {
        requireManager(session);
        return jdbc.queryForMap("""
                SELECT COALESCE(SUM(total_amount), 0) AS total_sales,
                       COUNT(*) AS completed_transactions,
                       COALESCE(SUM((SELECT SUM(quantity) FROM sale_items si WHERE si.sale_id = s.id)), 0) AS units_sold
                FROM sales s WHERE created_at >= ? AND created_at < (?::date + INTERVAL '1 day')
                """, from, to);
    }

    @GetMapping("/sales")
    public List<Map<String, Object>> sales(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                           HttpSession session) {
        requireManager(session);
        return jdbc.queryForList("""
                SELECT invoice_number, customer_name, subtotal, discount_amount, total_amount,
                       paid_amount, change_amount, payment_method, created_at
                FROM sales WHERE created_at >= ? AND created_at < (?::date + INTERVAL '1 day')
                ORDER BY created_at DESC
                """, from, to);
    }

    @GetMapping("/best-sellers")
    public List<Map<String, Object>> bestSellers(@RequestParam(defaultValue = "10") int limit,
                                                 HttpSession session) {
        requireManager(session);
        return jdbc.queryForList("""
                SELECT product_id, product_name, SUM(quantity) AS units_sold, SUM(line_total) AS revenue
                FROM sale_items GROUP BY product_id, product_name ORDER BY units_sold DESC LIMIT ?
                """, Math.min(Math.max(limit, 1), 50));
    }

    @GetMapping("/low-stock")
    public List<Map<String, Object>> lowStock(HttpSession session) {
        requireManager(session);
        return jdbc.queryForList("""
                SELECT id, product_code, name, category, quantity, minimum_quantity
                FROM products WHERE active = TRUE AND quantity <= minimum_quantity ORDER BY quantity, name
                """);
    }

    @GetMapping("/sales-series")
    public List<Map<String, Object>> salesSeries(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                                 HttpSession session) {
        requireManager(session);
        return jdbc.queryForList("""
                SELECT created_at::date AS sales_date, COALESCE(SUM(total_amount), 0) AS total_sales
                FROM sales
                WHERE created_at >= ? AND created_at < (?::date + INTERVAL '1 day')
                GROUP BY created_at::date ORDER BY sales_date
                """, from, to);
    }

    private static SessionUser requireManager(HttpSession session) {
        var user = AuthController.current(session);
        if (!user.canViewReports()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager permission required");
        }
        return user;
    }
}