package pl.edu.pwr.ztw.books.api;

import jakarta.validation.constraints.NotNull;
import pl.edu.pwr.ztw.books.models.Role;

public record UpdateRoleRequest(
        @NotNull(message = "role must not be null") Role role
) {
}
