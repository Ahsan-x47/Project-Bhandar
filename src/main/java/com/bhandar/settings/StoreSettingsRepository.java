package com.bhandar.settings;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class StoreSettingsRepository {
    private final JdbcTemplate jdbc;

    public StoreSettingsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public StoreSettings get() {
        return jdbc.queryForObject("SELECT store_name, logo_data FROM store_settings WHERE id = 1",
                (rs, row) -> new StoreSettings(rs.getString("store_name"), rs.getString("logo_data")));
    }

    public StoreSettings update(String storeName, String logoData) {
        jdbc.update("""
                UPDATE store_settings SET store_name = ?, logo_data = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = 1
                """, storeName, logoData);
        return get();
    }
}