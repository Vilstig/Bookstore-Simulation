package pl.edu.pwr.ztw.books.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record RentalCreateRequest(
        @NotBlank String bookId,
        @NotBlank String readerId,
        @NotNull LocalDate rentalDate
) {}

