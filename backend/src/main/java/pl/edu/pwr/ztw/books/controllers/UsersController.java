package pl.edu.pwr.ztw.books.controllers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.edu.pwr.ztw.books.api.ConflictException;
import pl.edu.pwr.ztw.books.api.PageResponse;
import pl.edu.pwr.ztw.books.api.UpdateRoleRequest;
import pl.edu.pwr.ztw.books.api.UserResponse;
import pl.edu.pwr.ztw.books.models.User;
import pl.edu.pwr.ztw.books.services.IUsersService;

import java.util.List;

@RestController
@RequestMapping("/users")
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class UsersController {

    private final IUsersService usersService;

    public UsersController(IUsersService usersService) {
        this.usersService = usersService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> listUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 200) String search
    ) {
        List<UserResponse> users = usersService.getUsers(search).stream()
                .map(UserResponse::from)
                .toList();
        return ResponseEntity.ok(PageResponse.of(users, page, size));
    }

    @PatchMapping("/{id}/role")
    public ResponseEntity<UserResponse> updateUserRole(
            @PathVariable("id") String id,
            @Valid @RequestBody UpdateRoleRequest request,
            @AuthenticationPrincipal User caller
    ) {
        if (caller != null && id.equals(caller.getId())) {
            throw new ConflictException("Admins cannot change their own role");
        }
        User updated = usersService.updateRole(id, request.role());
        return ResponseEntity.ok(UserResponse.from(updated));
    }
}
