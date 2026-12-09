package com.bhandar.setup;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SystemSettingsRepository {
    private final JdbcTemplate jdbc;

    public SystemSettingsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean isSetupCompleted() {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1 FROM app_users
                    WHERE role = 'ADMIN' AND active = TRUE AND account_status = 'ACTIVE'
                )
                """, Boolean.class));
    }

    public void markSetupCompleted(long userId) {
        jdbc.update("""
                UPDATE system_settings SET setup_completed = TRUE,
                    setup_completed_at = CURRENT_TIMESTAMP, setup_completed_by = ?
                WHERE id = 1
                """, userId);
    }

    public void reset() {
        jdbc.update("""
                UPDATE system_settings SET setup_completed = FALSE,
                    setup_completed_at = NULL, setup_completed_by = NULL
                WHERE id = 1
                """);
    }
}