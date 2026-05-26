package pl.edu.pwr.ztw.books.api;

public record StatsSummaryResponse(
        int totalAuthors,
        int totalBooks,
        int totalReaders,
        int totalRentals,
        int activeRentals,
        int returnedRentals,
        double avgRentalDays
) {
}
