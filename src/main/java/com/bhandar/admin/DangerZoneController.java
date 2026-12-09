package com.bhandar.admin;

import com.bhandar.auth.AuthController;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/danger")
public class DangerZoneController {
    private final DangerZoneService dangerZone;

    public DangerZoneController(DangerZoneService dangerZone) {
        this.dangerZone = dangerZone;
    }

    @PostMapping("/verify")
    public Map<String, String> verify(@Valid @RequestBody DangerRequest request, HttpSession session) {
        dangerZone.verify(AuthController.current(session), toServiceRequest(request));
        session.setAttribute("bhandar.danger.verified", Boolean.TRUE);
        return Map.of("message", "Verification complete. Download the PDF snapshot before continuing.");
    }

    @GetMapping(value = "/backup.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> backup(HttpSession session) {
        var admin = AuthController.current(session);
        if (!Boolean.TRUE.equals(session.getAttribute("bhandar.danger.verified"))) {
            return ResponseEntity.status(403).build();
        }
        var request = new DangerZoneService.DangerRequest("", "", "DELETE STORE", false);
        var pdf = dangerZone.createPdfWithoutRecheck(admin, request);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename("bhandar-final-snapshot.pdf").build().toString()).body(pdf);
    }

    @PostMapping("/delete")
    public Map<String, String> delete(@Valid @RequestBody DangerRequest request, HttpSession session) {
        if (!Boolean.TRUE.equals(session.getAttribute("bhandar.danger.verified"))) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "Complete verification and download the snapshot first");
        }
        dangerZone.deleteStoreData(AuthController.current(session), toServiceRequest(request));
        session.invalidate();
        return Map.of("message", "Store data deleted");
    }

    private static DangerZoneService.DangerRequest toServiceRequest(DangerRequest request) {
        return new DangerZoneService.DangerRequest(request.password(), request.storeName(), request.confirmation(), request.backupConfirmed());
    }

    public record DangerRequest(@NotBlank String password, @NotBlank String storeName,
                                @NotBlank String confirmation, boolean backupConfirmed) {}
}