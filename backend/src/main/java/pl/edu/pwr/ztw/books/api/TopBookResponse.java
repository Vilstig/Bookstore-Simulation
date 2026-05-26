package pl.edu.pwr.ztw.books.api;

public record TopBookResponse(
        String bookId,
        String title,
        String authorName,
        int rentalCount
) {
}
