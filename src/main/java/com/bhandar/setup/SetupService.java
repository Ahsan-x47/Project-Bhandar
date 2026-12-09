package com.bhandar.setup;

import com.bhandar.settings.StoreSettingsRepository;
import com.bhandar.user.Role;
import com.bhandar.user.UserRepository;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SetupService {
    private final SystemSettingsRepository systemSettings;
    private final UserRepository users;
    private final StoreSettingsRepository storeSettings;
    private final PasswordEncoder encoder;

    public SetupService(SystemSettingsRepository systemSettings, UserRepository users,
                        StoreSettingsRepository storeSettings, PasswordEncoder encoder) {
        this.systemSettings = systemSettings;
        this.users = users;
        this.storeSettings = storeSettings;
        this.encoder = encoder;
    }

    @Transactional
    public Map<String, String> complete(SetupRequest request) {
        if (systemSettings.isSetupCompleted() || users.hasActiveAdministrator()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bhandar setup is already complete");
        }
        if (users.findByUsername(request.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        if (request.logoData() != null && !request.logoData().startsWith("data:image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Logo must be an image");
        }
        users.create(request.username(), encoder.encode(request.password()), request.displayName(), Role.ADMIN);
        var admin = users.findByUsername(request.username()).orElseThrow();
        storeSettings.update(request.storeName().trim(), request.logoData());
        systemSettings.markSetupCompleted(admin.id());
        return Map.of("message", "Setup complete. You can now sign in.");
    }

    public record SetupRequest(String storeName, String displayName, String username,
                               String password, String logoData) {}
}