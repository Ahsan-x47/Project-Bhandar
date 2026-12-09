package com.bhandar.settings;

import com.bhandar.auth.AuthController;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/settings/store")
public class StoreSettingsController {
    private final StoreSettingsRepository settings;

    public StoreSettingsController(StoreSettingsRepository settings) {
        this.settings = settings;
    }

    @GetMapping
    public StoreSettings get(HttpSession session) {
        AuthController.current(session);
        return settings.get();
    }

    @PutMapping
    public StoreSettings update(@Valid @RequestBody StoreSettingsRequest request, HttpSession session) {
        if (!AuthController.current(session).canManageUsers()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator permission required");
        }
        if (request.logoData() != null && !request.logoData().startsWith("data:image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Logo must be an image");
        }
        return settings.update(request.storeName().trim(), request.logoData());
    }

    public record StoreSettingsRequest(@NotBlank @Size(max = 160) String storeName,
                                       @Size(max = 2_000_000) String logoData) {}
}