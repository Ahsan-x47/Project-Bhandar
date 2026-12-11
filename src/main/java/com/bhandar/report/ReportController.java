package com.bhandar.report;

import com.bhandar.auth.AuthController;
import com.bhandar.user.Role;
import com.bhandar.user.SessionUser;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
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
    private static final String SALES_FILTER = """
             WHERE s.created_at >= ? AND s.created_at < (?::date + INTERVAL '1 day')
               AND (? = '' OR LOWER(s.invoice_number) LIKE ?
                    OR LOWER(COALESCE(s.customer_name, '')) LIKE ?
                    OR LOWER(u.display_name) LIKE ?)
               AND (? = FALSE OR s.cashier_id = ?)
            """;

    private final JdbcTemplate jdbc;

    public ReportController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                       HttpSession session) {
        var user = requireDashboardAccess(session);
        var cashierOnly = user.role() == Role.CASHIER;
        return jdbc.queryForMap("""
                SELECT COALESCE(SUM(total_amount), 0) AS total_sales,
                       COUNT(*) AS completed_transactions,
                       COALESCE(SUM((SELECT SUM(quantity) FROM sale_items si WHERE si.sale_id = s.id)), 0) AS units_sold
                FROM sales s
                WHERE s.created_at >= ? AND s.created_at < (?::date + INTERVAL '1 day')
                  AND (? = FALSE OR s.cashier_id = ?)
                """, from, to, cashierOnly, user.id());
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

    @GetMapping("/recent-sales")
    public List<Map<String, Object>> recentSales(@RequestParam(defaultValue = "5") int limit,
                                                 HttpSession session) {
        requireManager(session);
        return jdbc.queryForList("""
                SELECT s.invoice_number, s.customer_name, u.display_name AS cashier_name,
                       s.total_amount, s.payment_method, s.created_at
                FROM sales s JOIN app_users u ON u.id = s.cashier_id
                ORDER BY s.created_at DESC, s.id DESC LIMIT ?
                """, Math.min(Math.max(limit, 1), 10));
    }

    @GetMapping("/sales-history")
    public SalesHistoryPage salesHistory(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                         @RequestParam(defaultValue = "") String search,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "25") int size,
                                         HttpSession session) {
        var user = AuthController.current(session);
        var cashierOnly = user.role() == Role.CASHIER;
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start date must not be after end date");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid sales history page");
        }

        var term = search.trim().toLowerCase(Locale.ROOT);
        if (term.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search text is too long");
        }
        var pattern = "%" + term + "%";
        var total = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM sales s JOIN app_users u ON u.id = s.cashier_id
                """ + SALES_FILTER, Long.class, from, to, term, pattern, pattern, pattern, cashierOnly, user.id());
        var offset = (long) page * size;
        var items = jdbc.queryForList("""
                SELECT s.invoice_number, s.customer_name, u.display_name AS cashier_name,
                       s.subtotal, s.discount_amount, s.total_amount, s.payment_method, s.created_at
                FROM sales s JOIN app_users u ON u.id = s.cashier_id
                """ + SALES_FILTER + """
                ORDER BY s.created_at DESC, s.id DESC
                LIMIT ? OFFSET ?
                """, from, to, term, pattern, pattern, pattern, cashierOnly, user.id(), size, offset);
        return new SalesHistoryPage(items, total, page, size);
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
        var user = requireDashboardAccess(session);
        var cashierOnly = user.role() == Role.CASHIER;
        return jdbc.queryForList("""
                SELECT created_at::date AS sales_date, COALESCE(SUM(total_amount), 0) AS total_sales
                FROM sales
                WHERE created_at >= ? AND created_at < (?::date + INTERVAL '1 day')
                  AND (? = FALSE OR cashier_id = ?)
                GROUP BY created_at::date ORDER BY sales_date
                """, from, to, cashierOnly, user.id());
    }

    private static SessionUser requireDashboardAccess(HttpSession session) {
        var user = AuthController.current(session);
        if (!user.canViewReports() && user.role() != Role.CASHIER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager permission required");
        }
        return user;
    }

    private static SessionUser requireManager(HttpSession session) {
        var user = AuthController.current(session);
        if (!user.canViewReports()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager permission required");
        }
        return user;
    }

    public record SalesHistoryPage(List<Map<String, Object>> items, long total, int page, int size) {}
}