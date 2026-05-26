package pl.edu.pwr.ztw.books.api;

import jakarta.validation.constraints.NotBlank;

public record GoogleLoginRequest(
        @NotBlank(message = "idToken must not be blank") String idToken
) {
}
