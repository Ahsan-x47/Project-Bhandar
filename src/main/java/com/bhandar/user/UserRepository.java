package com.bhandar.user;

import java.util.Optional;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<StoredUser> findByUsername(String username) {
        return jdbc.query("""
                SELECT id, username, password_hash, display_name, role, active, account_status, requested_role
                FROM app_users WHERE username = ?
                """, (rs, row) -> new StoredUser(
                rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("display_name"), Role.valueOf(rs.getString("role")), rs.getBoolean("active"),
                AccountStatus.valueOf(rs.getString("account_status")),
                rs.getString("requested_role") == null ? null : Role.valueOf(rs.getString("requested_role"))), username)
                .stream().findFirst();
    }

    public boolean exists() {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM app_users)", Boolean.class));
    }

    public boolean hasActiveAdministrator() {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM app_users
                    WHERE role = 'ADMIN' AND active = TRUE AND account_status = 'ACTIVE'
                )
                """, Boolean.class));
    }

    public void create(String username, String passwordHash, String displayName, Role role) {
        jdbc.update("""
                INSERT INTO app_users(username, password_hash, display_name, role, account_status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """,
                username, passwordHash, displayName, role.name());
    }

    public void createPending(String username, String passwordHash, String displayName, Role requestedRole) {
        jdbc.update("""
                INSERT INTO app_users(username, password_hash, display_name, role, account_status, requested_role)
                VALUES (?, ?, ?, 'CASHIER', 'PENDING', ?)
                """, username, passwordHash, displayName, requestedRole.name());
    }

    public List<UserSummary> findAll() {
        return jdbc.query("""
                SELECT id, username, display_name, role, account_status, requested_role, created_at
                FROM app_users ORDER BY created_at DESC
                """, (rs, row) -> summary(rs));
    }

    public int approve(long id, Role role, long approverId) {
        return jdbc.update("""
                UPDATE app_users SET role = ?, account_status = 'ACTIVE', active = TRUE,
                    approved_by = ?, approved_at = CURRENT_TIMESTAMP
                WHERE id = ? AND account_status = 'PENDING'
                """, role.name(), approverId, id);
    }

    public int reject(long id, long approverId) {
        return jdbc.update("""
                UPDATE app_users SET account_status = 'REJECTED', active = FALSE,
                    approved_by = ?, approved_at = CURRENT_TIMESTAMP
                WHERE id = ? AND account_status = 'PENDING'
                """, approverId, id);
    }

    public int disable(long id) {
        return jdbc.update("""
                UPDATE app_users SET account_status = 'DISABLED', active = FALSE
                WHERE id = ? AND role <> 'ADMIN'
                """, id);
    }

    public int enable(long id) {
        return jdbc.update("""
                UPDATE app_users SET account_status = 'ACTIVE', active = TRUE
                WHERE id = ? AND role <> 'ADMIN' AND account_status = 'DISABLED'
                """, id);
    }

    public int updateRole(long id, Role role) {
        return jdbc.update("""
                UPDATE app_users SET role = ?
                WHERE id = ? AND account_status = 'ACTIVE' AND role <> 'ADMIN'
                """, role.name(), id);
    }

    public boolean hasBusinessActivity(long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM sales WHERE cashier_id = ?)
                    OR EXISTS (SELECT 1 FROM stock_movements WHERE user_id = ?)
                """, Boolean.class, id, id));
    }

    public int remove(long id) {
        return jdbc.update("DELETE FROM app_users WHERE id = ? AND role <> 'ADMIN'", id);
    }

    private UserSummary summary(java.sql.ResultSet rs) throws java.sql.SQLException {
        var requested = rs.getString("requested_role");
        return new UserSummary(rs.getLong("id"), rs.getString("username"), rs.getString("display_name"),
                Role.valueOf(rs.getString("role")), AccountStatus.valueOf(rs.getString("account_status")),
                requested == null ? null : Role.valueOf(requested), rs.getObject("created_at"));
    }

    public record StoredUser(long id, String username, String passwordHash, String displayName, Role role,
                             boolean active, AccountStatus accountStatus, Role requestedRole) {}

    public record UserSummary(long id, String username, String displayName, Role role,
                              AccountStatus accountStatus, Role requestedRole, Object createdAt) {}
}