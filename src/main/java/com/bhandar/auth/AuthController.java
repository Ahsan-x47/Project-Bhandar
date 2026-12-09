package com.bhandar.auth;

import com.bhandar.user.Role;
import com.bhandar.user.SessionUser;
import com.bhandar.user.UserRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String SESSION_USER = "bhandar.user";
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @PostMapping("/login")
    public SessionUser login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        var user = users.findByUsername(request.username())
            .filter(candidate -> candidate.active() && candidate.accountStatus() == com.bhandar.user.AccountStatus.ACTIVE
                && encoder.matches(request.password(), candidate.passwordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        var current = new SessionUser(user.id(), user.username(), user.displayName(), user.role());
        session.setAttribute(SESSION_USER, current);
        return current;
    }

    @PostMapping("/register")
    public Map<String, String> register(@Valid @RequestBody RegisterRequest request) {
        if (request.requestedRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrator accounts must be created during system setup");
        }
        if (users.findByUsername(request.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        users.createPending(request.username(), encoder.encode(request.password()), request.displayName(), request.requestedRole());
        return Map.of("message", "Access request submitted for administrator approval");
    }

    @GetMapping("/me")
    public SessionUser me(HttpSession session) {
        return current(session);
    }

    @PostMapping("/logout")
    public void logout(HttpSession session) {
        session.invalidate();
    }

    public static SessionUser current(HttpSession session) {
        var user = session.getAttribute(SESSION_USER);
        if (!(user instanceof SessionUser current)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in required");
        }
        return current;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record RegisterRequest(@NotBlank String username, @NotBlank String password,
                                  @NotBlank String displayName, @NotNull Role requestedRole) {}
}