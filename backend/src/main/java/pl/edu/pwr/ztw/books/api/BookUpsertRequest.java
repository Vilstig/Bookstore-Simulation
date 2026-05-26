package pl.edu.pwr.ztw.books.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record BookUpsertRequest(
        @NotBlank String title,
        @NotBlank String authorId,
        @Positive int pages
) {}

