package pl.edu.pwr.ztw.books.api;

public record TopAuthorResponse(
        String authorId,
        String name,
        String surname,
        int bookCount,
        int rentalCount
) {
}
