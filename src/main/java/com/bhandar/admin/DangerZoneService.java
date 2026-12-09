package com.bhandar.admin;

import com.bhandar.settings.StoreSettingsRepository;
import com.bhandar.setup.SystemSettingsRepository;
import com.bhandar.user.SessionUser;
import com.bhandar.user.UserRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.time.OffsetDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DangerZoneService {
    private static final String DELETE_PHRASE = "DELETE STORE";
    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final StoreSettingsRepository storeSettings;
    private final SystemSettingsRepository systemSettings;
    private final PasswordEncoder encoder;

    public DangerZoneService(JdbcTemplate jdbc, UserRepository users, StoreSettingsRepository storeSettings,
                             SystemSettingsRepository systemSettings, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.users = users;
        this.storeSettings = storeSettings;
        this.systemSettings = systemSettings;
        this.encoder = encoder;
    }

    public void verify(SessionUser admin, DangerRequest request) {
        requireAdmin(admin, request);
        requestBackupConfirmation(request, false);
    }

    public byte[] createPdf(SessionUser admin, DangerRequest request) {
        requireAdmin(admin, request);
        return createPdfInternal();
    }

    public byte[] createPdfWithoutRecheck(SessionUser admin, DangerRequest request) {
        if (!admin.canManageUsers()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator permission required");
        }
        return createPdfInternal();
    }

    private byte[] createPdfInternal() {
        var store = storeSettings.get();
        var products = jdbc.queryForList("SELECT product_code, name, category, quantity, minimum_quantity, selling_price FROM products ORDER BY name");
        var usersList = jdbc.queryForList("SELECT username, display_name, role, account_status FROM app_users ORDER BY username");
        var sales = jdbc.queryForMap("SELECT COUNT(*) AS count, COALESCE(SUM(total_amount), 0) AS total FROM sales");
        try {
            var output = new ByteArrayOutputStream();
            var document = new Document();
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph(store.storeName() + " - Final data snapshot"));
            document.add(new Paragraph("Generated: " + OffsetDateTime.now()));
            document.add(new Paragraph("This PDF is a summary only. The PostgreSQL backup is the restorable backup."));
            document.add(new Paragraph("Sales: " + sales.get("count") + " transactions, total " + sales.get("total")));
            document.add(new Paragraph("Users:"));
            for (var user : usersList) {
                document.add(new Paragraph("- " + user.get("display_name") + " (" + user.get("username") + ", "
                        + user.get("role") + ", " + user.get("account_status") + ")"));
            }
            document.add(new Paragraph("Products and stock:"));
            for (var product : products) {
                document.add(new Paragraph("- " + product.get("product_code") + " | " + product.get("name")
                        + " | " + product.get("category") + " | quantity " + product.get("quantity")
                        + " | minimum " + product.get("minimum_quantity") + " | price " + product.get("selling_price")));
            }
            document.close();
            return output.toByteArray();
        } catch (DocumentException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not create the PDF snapshot", exception);
        }
    }

    @Transactional
    public void deleteStoreData(SessionUser admin, DangerRequest request) {
        requireAdmin(admin, request);
        requestBackupConfirmation(request, true);
        jdbc.update("DELETE FROM sale_items");
        jdbc.update("DELETE FROM stock_movements");
        jdbc.update("DELETE FROM sales");
        jdbc.update("DELETE FROM products");
        jdbc.update("DELETE FROM discounts");
        systemSettings.reset();
        jdbc.update("DELETE FROM app_users");
        storeSettings.update("Bhandar", null);
    }

    private void requireAdmin(SessionUser admin, DangerRequest request) {
        if (!admin.canManageUsers()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator permission required");
        }
        var stored = users.findByUsername(admin.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Administrator account not found"));
        if (!encoder.matches(request.password(), stored.passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Administrator password is incorrect");
        }
        if (!storeSettings.get().storeName().equals(request.storeName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Store name does not match");
        }
        if (!DELETE_PHRASE.equals(request.confirmation())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type DELETE STORE exactly");
        }
    }

    private static void requestBackupConfirmation(DangerRequest request, boolean required) {
        if (required && !request.backupConfirmed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Download and confirm the backup first");
        }
    }

    public record DangerRequest(String password, String storeName, String confirmation, boolean backupConfirmed) {}
}