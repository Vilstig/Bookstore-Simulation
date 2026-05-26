package pl.edu.pwr.ztw.books.api;

public record TopReaderResponse(
        String readerId,
        String name,
        String surname,
        int totalRentals,
        int activeRentals
) {
}
