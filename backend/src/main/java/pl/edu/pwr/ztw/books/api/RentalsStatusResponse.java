package pl.edu.pwr.ztw.books.api;

public record RentalsStatusResponse(
        int active,
        int returned
) {
}
