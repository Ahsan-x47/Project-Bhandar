package com.bhandar.setup;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/setup")
public class SetupController {
    private final SystemSettingsRepository systemSettings;
    private final SetupService setup;

    public SetupController(SystemSettingsRepository systemSettings, SetupService setup) {
        this.systemSettings = systemSettings;
        this.setup = setup;
    }

    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("setupRequired", !systemSettings.isSetupCompleted());
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> complete(@Valid @RequestBody SetupRequest request) {
        return ResponseEntity.ok(setup.complete(new SetupService.SetupRequest(
                request.storeName(), request.displayName(), request.username(), request.password(), request.logoData())));
    }

    public record SetupRequest(@NotBlank @Size(max = 160) String storeName,
                               @NotBlank @Size(max = 120) String displayName,
                               @NotBlank @Size(max = 80) String username,
                               @NotBlank @Size(min = 8, max = 120) String password,
                               @Size(max = 2_000_000) String logoData) {}
}