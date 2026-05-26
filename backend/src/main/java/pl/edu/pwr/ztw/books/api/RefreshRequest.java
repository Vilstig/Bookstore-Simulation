package pl.edu.pwr.ztw.books.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshRequest(
        @NotBlank @Size(max = 4096) String refreshToken
) {
}
