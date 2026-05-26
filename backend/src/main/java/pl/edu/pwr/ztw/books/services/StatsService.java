package pl.edu.pwr.ztw.books.services;

import org.springframework.stereotype.Service;
import pl.edu.pwr.ztw.books.api.MonthlyBucketResponse;
import pl.edu.pwr.ztw.books.api.RentalsStatusResponse;
import pl.edu.pwr.ztw.books.api.StatsSummaryResponse;
import pl.edu.pwr.ztw.books.api.TopAuthorResponse;
import pl.edu.pwr.ztw.books.api.TopBookResponse;
import pl.edu.pwr.ztw.books.api.TopReaderResponse;
import pl.edu.pwr.ztw.books.models.Author;
import pl.edu.pwr.ztw.books.models.Book;
import pl.edu.pwr.ztw.books.models.Period;
import pl.edu.pwr.ztw.books.models.Reader;
import pl.edu.pwr.ztw.books.models.Rental;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class StatsService implements IStatsService {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final IAuthorsService authorsService;
    private final IBooksService booksService;
    private final IReadersService readersService;
    private final IRentalsService rentalsService;

    public StatsService(IAuthorsService authorsService,
                        IBooksService booksService,
                        IReadersService readersService,
                        IRentalsService rentalsService) {
        this.authorsService = authorsService;
        this.booksService = booksService;
        this.readersService = readersService;
        this.rentalsService = rentalsService;
    }

    private record Snapshot(List<Author> authors, List<Book> books,
                            List<Reader> readers, List<Rental> rentals) {}

    private Snapshot snapshot() {
        return new Snapshot(
                authorsService.getAuthors(null),
                booksService.getBooks(null),
                readersService.getReaders(null),
                rentalsService.getAllRentals(null)
        );
    }

    /**
     * Filter rentals to those whose rentalDate falls within the period (inclusive lower bound)
     * relative to {@code today}. Period TOTAL passes everything through.
     */
    private static List<Rental> filterByPeriod(List<Rental> rentals, Period period, LocalDate today) {
        LocalDate start = period.startDate(today);
        if (start == null) return rentals;
        return rentals.stream()
                .filter(r -> r.getRentalDate() != null && !r.getRentalDate().isBefore(start))
                .toList();
    }

    private static final class AuthorAgg {
        int bookCount;
        int rentalCount;
    }

    private static final class ReaderAgg {
        int totalRentals;
        int activeRentals;
    }

    @Override
    public StatsSummaryResponse getSummary(Period period, LocalDate today) {
        Snapshot s = snapshot();
        List<Rental> rentals = filterByPeriod(s.rentals(), period, today);

        int totalRentals = rentals.size();
        int activeRentals = 0;
        long totalDays = 0L;
        int returnedRentals = 0;
        for (Rental r : rentals) {
            if (r.getReturnDate() == null) {
                activeRentals++;
            } else {
                returnedRentals++;
                if (r.getRentalDate() != null) {
                    totalDays += ChronoUnit.DAYS.between(r.getRentalDate(), r.getReturnDate());
                }
            }
        }
        double avgRentalDays = returnedRentals == 0 ? 0.0 : (double) totalDays / returnedRentals;

        // Entity totals stay unfiltered (interpretation A).
        return new StatsSummaryResponse(
                s.authors().size(),
                s.books().size(),
                s.readers().size(),
                totalRentals,
                activeRentals,
                returnedRentals,
                avgRentalDays
        );
    }

    @Override
    public List<TopBookResponse> getTopBooks(int limit, Period period, LocalDate today) {
        List<Rental> rentals = filterByPeriod(rentalsService.getAllRentals(null), period, today);
        Map<String, Integer> countByBook = new HashMap<>();
        Map<String, Book> booksById = new HashMap<>();
        for (Rental r : rentals) {
            Book b = r.getBook();
            if (b == null || b.getId() == null) continue;
            countByBook.merge(b.getId(), 1, Integer::sum);
            booksById.putIfAbsent(b.getId(), b);
        }
        return countByBook.entrySet().stream()
                .map(e -> {
                    Book b = booksById.get(e.getKey());
                    String authorName = "";
                    if (b != null && b.getAuthor() != null) {
                        Author a = b.getAuthor();
                        authorName = (Objects.requireNonNullElse(a.getName(), "") + " " + Objects.requireNonNullElse(a.getSurname(), "")).trim();
                    }
                    String title = b != null ? Objects.requireNonNullElse(b.getTitle(), "") : "";
                    return new TopBookResponse(e.getKey(), title, authorName, e.getValue());
                })
                .sorted(Comparator.comparingInt(TopBookResponse::rentalCount).reversed())
                .limit(Math.max(0, limit))
                .toList();
    }

    @Override
    public List<TopAuthorResponse> getTopAuthors(int limit, Period period, LocalDate today) {
        Snapshot s = snapshot();
        List<Rental> rentals = filterByPeriod(s.rentals(), period, today);

        // book id -> rental count (period-filtered)
        Map<String, Integer> rentalCountByBook = new HashMap<>();
        for (Rental r : rentals) {
            Book b = r.getBook();
            if (b == null || b.getId() == null) continue;
            rentalCountByBook.merge(b.getId(), 1, Integer::sum);
        }

        // bookCount stays unfiltered (entity attribute); rentalCount is period-filtered.
        Map<String, AuthorAgg> aggByAuthor = new HashMap<>();
        for (Book b : s.books()) {
            if (b.getAuthor() == null || b.getAuthor().getId() == null) continue;
            AuthorAgg agg = aggByAuthor.computeIfAbsent(b.getAuthor().getId(), k -> new AuthorAgg());
            agg.bookCount += 1;
            agg.rentalCount += rentalCountByBook.getOrDefault(b.getId(), 0);
        }

        return s.authors().stream()
                .map(a -> {
                    AuthorAgg agg = aggByAuthor.getOrDefault(a.getId(), new AuthorAgg());
                    return new TopAuthorResponse(
                            a.getId(),
                            Objects.requireNonNullElse(a.getName(), ""),
                            Objects.requireNonNullElse(a.getSurname(), ""),
                            agg.bookCount,
                            agg.rentalCount
                    );
                })
                .filter(t -> t.rentalCount() > 0)
                .sorted(Comparator.comparingInt(TopAuthorResponse::rentalCount).reversed())
                .limit(Math.max(0, limit))
                .toList();
    }

    @Override
    public List<TopReaderResponse> getTopReaders(int limit, Period period, LocalDate today) {
        List<Reader> readers = readersService.getReaders(null);
        List<Rental> rentals = filterByPeriod(rentalsService.getAllRentals(null), period, today);

        Map<String, ReaderAgg> aggByReader = new HashMap<>();
        for (Rental r : rentals) {
            Reader reader = r.getReader();
            if (reader == null || reader.getId() == null) continue;
            ReaderAgg agg = aggByReader.computeIfAbsent(reader.getId(), k -> new ReaderAgg());
            agg.totalRentals += 1;
            if (r.getReturnDate() == null) {
                agg.activeRentals += 1;
            }
        }

        return readers.stream()
                .map(r -> {
                    ReaderAgg agg = aggByReader.getOrDefault(r.getId(), new ReaderAgg());
                    return new TopReaderResponse(
                            r.getId(),
                            Objects.requireNonNullElse(r.getName(), ""),
                            Objects.requireNonNullElse(r.getSurname(), ""),
                            agg.totalRentals,
                            agg.activeRentals
                    );
                })
                .filter(t -> t.totalRentals() > 0)
                .sorted(Comparator.comparingInt(TopReaderResponse::totalRentals).reversed())
                .limit(Math.max(0, limit))
                .toList();
    }

    @Override
    public List<MonthlyBucketResponse> getRentalsByMonth(LocalDate today) {
        // Always last 12 months — intrinsic time-series, not affected by period selector.
        YearMonth current = YearMonth.from(today);
        List<YearMonth> months = new ArrayList<>(12);
        for (int i = 11; i >= 0; i--) {
            months.add(current.minusMonths(i));
        }

        Map<YearMonth, Integer> counts = new HashMap<>();
        for (Rental r : rentalsService.getAllRentals(null)) {
            if (r.getRentalDate() == null) continue;
            YearMonth ym = YearMonth.from(r.getRentalDate());
            counts.merge(ym, 1, Integer::sum);
        }

        List<MonthlyBucketResponse> result = new ArrayList<>(12);
        for (YearMonth ym : months) {
            result.add(new MonthlyBucketResponse(ym.format(MONTH_FORMAT), counts.getOrDefault(ym, 0)));
        }
        return result;
    }

    @Override
    public RentalsStatusResponse getRentalsStatus(Period period, LocalDate today) {
        List<Rental> rentals = filterByPeriod(rentalsService.getAllRentals(null), period, today);
        int active = 0;
        int returned = 0;
        for (Rental r : rentals) {
            if (r.getReturnDate() == null) {
                active++;
            } else {
                returned++;
            }
        }
        return new RentalsStatusResponse(active, returned);
    }
}
