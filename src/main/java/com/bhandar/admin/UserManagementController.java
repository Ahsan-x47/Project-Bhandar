package com.bhandar.admin;

import com.bhandar.auth.AuthController;
import com.bhandar.user.Role;
import com.bhandar.user.UserRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserManagementController {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserManagementController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @PostMapping
    public void create(@Valid @RequestBody CreateUserRequest request, HttpSession session) {
        requireAdmin(session);
        requireAssignableRole(request.role());
        if (users.findByUsername(request.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
        users.create(request.username(), encoder.encode(request.password()), request.displayName(), request.role());
    }

    @GetMapping
    public List<UserRepository.UserSummary> list(HttpSession session) {
        requireAdmin(session);
        return users.findAll();
    }

    @PostMapping("/{id}/approve")
    public void approve(@PathVariable long id, @Valid @RequestBody RoleRequest request, HttpSession session) {
        var admin = requireAdmin(session);
        requireAssignableRole(request.role());
        if (users.approve(id, request.role(), admin.id()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending account not found");
        }
    }

    @PostMapping("/{id}/reject")
    public void reject(@PathVariable long id, HttpSession session) {
        var admin = requireAdmin(session);
        if (users.reject(id, admin.id()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending account not found");
        }
    }

    @PutMapping("/{id}/role")
    public void changeRole(@PathVariable long id, @Valid @RequestBody RoleRequest request, HttpSession session) {
        requireAdmin(session);
        requireAssignableRole(request.role());
        if (users.updateRole(id, request.role()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active account not found");
        }
    }

    @PostMapping("/{id}/disable")
    public void disable(@PathVariable long id, HttpSession session) {
        requireAdmin(session);
        if (users.disable(id) == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrator accounts cannot be disabled");
        }
    }

    @PostMapping("/{id}/enable")
    public void enable(@PathVariable long id, HttpSession session) {
        requireAdmin(session);
        if (users.enable(id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Disabled account not found");
        }
    }

    @DeleteMapping("/{id}")
    public void remove(@PathVariable long id, HttpSession session) {
        var admin = requireAdmin(session);
        if (id == admin.id()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot remove your own administrator account");
        }
        if (users.hasBusinessActivity(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This account is linked to sales or stock history. Disable it instead.");
        }
        if (users.remove(id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found");
        }
    }

    @GetMapping("/me/permissions")
    public Object permissions(HttpSession session) {
        return AuthController.current(session);
    }

    private static com.bhandar.user.SessionUser requireAdmin(HttpSession session) {
        var admin = AuthController.current(session);
        if (!admin.canManageUsers()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator permission required");
        }
        return admin;
    }

    private static void requireAssignableRole(Role role) {
        if (role == null || role == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only manager or cashier roles can be assigned");
        }
    }

    public record CreateUserRequest(@NotBlank String username, @NotBlank String password,
                                    @NotBlank String displayName, @NotNull Role role) {}

    public record RoleRequest(@NotNull Role role) {}
}