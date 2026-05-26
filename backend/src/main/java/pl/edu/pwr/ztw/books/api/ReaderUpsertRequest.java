package pl.edu.pwr.ztw.books.api;

import jakarta.validation.constraints.NotBlank;

public record ReaderUpsertRequest(
        @NotBlank String name,
        @NotBlank String surname
) {}

