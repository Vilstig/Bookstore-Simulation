package pl.edu.pwr.ztw.books.seed;

import net.datafaker.Faker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.pwr.ztw.books.models.Author;
import pl.edu.pwr.ztw.books.models.Book;
import pl.edu.pwr.ztw.books.models.Reader;
import pl.edu.pwr.ztw.books.models.Rental;
import pl.edu.pwr.ztw.books.services.IAuthorsService;
import pl.edu.pwr.ztw.books.services.IBooksService;
import pl.edu.pwr.ztw.books.services.IReadersService;
import pl.edu.pwr.ztw.books.services.IRentalsService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final long SEED = 42L;
    private static final int AUTHOR_COUNT = 30;
    private static final int BOOK_COUNT = 80;
    private static final int READER_COUNT = 200;
    private static final int RENTAL_TARGET = 1200;
    private static final int MONTH_SPAN = 36;

    private final IAuthorsService authorsService;
    private final IBooksService booksService;
    private final IReadersService readersService;
    private final IRentalsService rentalsService;

    public DataSeeder(IAuthorsService authorsService,
                      IBooksService booksService,
                      IReadersService readersService,
                      IRentalsService rentalsService) {
        this.authorsService = authorsService;
        this.booksService = booksService;
        this.readersService = readersService;
        this.rentalsService = rentalsService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!authorsService.getAuthors(null).isEmpty()) {
            return;
        }

        Random rnd = new Random(SEED);
        Faker faker = new Faker(new Locale("pl"), rnd);

        List<Author> authors = seedAuthors(faker);
        List<Book> books = seedBooks(rnd, faker, authors);
        List<Reader> readers = seedReaders(faker);
        int rentalCount = seedRentals(rnd, books, readers);

        log.info("[seed] seeded {} authors, {} books, {} readers, {} rentals",
                authors.size(), books.size(), readers.size(), rentalCount);
    }

    private List<Author> seedAuthors(Faker faker) {
        List<Author> created = new ArrayList<>(AUTHOR_COUNT);
        for (int i = 0; i < AUTHOR_COUNT; i++) {
            Name n = polishName(faker);
            Author a = authorsService.addAuthor(new Author(null, n.first(), n.last()));
            created.add(a);
        }
        return created;
    }

    private List<Book> seedBooks(Random rnd, Faker faker, List<Author> authors) {
        // Shuffle authors and assign books with weight 1 / (rank + 3)
        List<Author> shuffled = new ArrayList<>(authors);
        Collections.shuffle(shuffled, rnd);
        double[] weights = new double[shuffled.size()];
        for (int i = 0; i < shuffled.size(); i++) {
            weights[i] = 1.0 / (i + 3);
        }

        List<Book> created = new ArrayList<>(BOOK_COUNT);
        for (int i = 0; i < BOOK_COUNT; i++) {
            int aIdx = weightedPick(weights, rnd);
            Author author = shuffled.get(aIdx);
            int pages = 80 + rnd.nextInt(720);
            String title = faker.book().title();
            Book b = booksService.addBook(new Book(null, title, author, pages));
            created.add(b);
        }
        return created;
    }

    private List<Reader> seedReaders(Faker faker) {
        List<Reader> created = new ArrayList<>(READER_COUNT);
        for (int i = 0; i < READER_COUNT; i++) {
            Name n = polishName(faker);
            Reader r = readersService.addReader(new Reader(null, n.first(), n.last()));
            created.add(r);
        }
        return created;
    }

    private int seedRentals(Random rnd, List<Book> books, List<Reader> readers) {
        if (books.isEmpty() || readers.isEmpty()) return 0;

        // Power-law popularity for books and readers via shuffled rank.
        List<Book> bookOrder = new ArrayList<>(books);
        Collections.shuffle(bookOrder, rnd);
        double[] bookWeights = new double[bookOrder.size()];
        for (int i = 0; i < bookOrder.size(); i++) {
            bookWeights[i] = 1.0 / (i + 5);
        }

        List<Reader> readerOrder = new ArrayList<>(readers);
        Collections.shuffle(readerOrder, rnd);
        double[] readerWeights = new double[readerOrder.size()];
        for (int i = 0; i < readerOrder.size(); i++) {
            readerWeights[i] = 1.0 / (i + 5);
        }

        // Build month weights (MONTH_SPAN months, oldest -> newest), linear ramp 1.0 -> 2.0
        // so recent year is denser than older years; LAST_YEAR < TOTAL by a clear margin.
        LocalDate today = LocalDate.now();
        YearMonth current = YearMonth.from(today);
        List<YearMonth> months = new ArrayList<>(MONTH_SPAN);
        for (int i = MONTH_SPAN - 1; i >= 0; i--) {
            months.add(current.minusMonths(i));
        }
        double[] monthWeights = new double[MONTH_SPAN];
        for (int i = 0; i < MONTH_SPAN; i++) {
            monthWeights[i] = 1.0 + 1.0 * (i / (double) (MONTH_SPAN - 1));
        }

        record Proposed(LocalDate rentalDate, Book book, Reader reader, boolean returns, int returnOffsetDays) {}

        List<Proposed> proposals = new ArrayList<>(RENTAL_TARGET);
        for (int i = 0; i < RENTAL_TARGET; i++) {
            int monthIdx = weightedPick(monthWeights, rnd);
            YearMonth ym = months.get(monthIdx);
            int dayMin = 1;
            int dayMax = ym.lengthOfMonth();
            if (ym.equals(current)) {
                dayMax = today.getDayOfMonth();
            }
            int day = dayMin + rnd.nextInt(dayMax - dayMin + 1);
            LocalDate rentalDate = ym.atDay(day);

            LocalDate floor = today.minusMonths(MONTH_SPAN);
            if (rentalDate.isBefore(floor)) rentalDate = floor;
            if (rentalDate.isAfter(today)) rentalDate = today;

            Book book = bookOrder.get(weightedPick(bookWeights, rnd));
            Reader reader = readerOrder.get(weightedPick(readerWeights, rnd));

            boolean returns = rnd.nextDouble() < 0.7;
            int offset = 1 + rnd.nextInt(60);
            proposals.add(new Proposed(rentalDate, book, reader, returns, offset));
        }

        proposals.sort(Comparator.comparing(Proposed::rentalDate));

        // Track currently-active rental id per bookId so we can return it before issuing a new one.
        Map<String, String> activeRentalByBook = new HashMap<>();
        Map<String, LocalDate> activeStartByBook = new HashMap<>();
        int created = 0;

        for (Proposed p : proposals) {
            String bookId = p.book().getId();

            // If book is currently active at p.rentalDate, force-return the existing active first.
            String activeId = activeRentalByBook.get(bookId);
            if (activeId != null) {
                LocalDate forcedReturn = p.rentalDate().minusDays(1);
                LocalDate startDate = activeStartByBook.get(bookId);
                if (startDate != null && forcedReturn.isBefore(startDate)) {
                    forcedReturn = startDate;
                }
                if (forcedReturn.isAfter(today)) {
                    forcedReturn = today;
                }
                try {
                    rentalsService.returnBook(activeId, forcedReturn);
                } catch (RuntimeException ex) {
                    log.warn("[seed] failed to force-return rental {} for book {}: {}",
                            activeId, bookId, ex.getMessage());
                }
                activeRentalByBook.remove(bookId);
                activeStartByBook.remove(bookId);
            }

            try {
                Rental rental = rentalsService.rentBook(bookId, p.reader().getId(), p.rentalDate());
                created++;

                if (p.returns()) {
                    LocalDate ret = p.rentalDate().plusDays(p.returnOffsetDays());
                    if (ret.isAfter(today)) ret = today;
                    if (ret.isBefore(p.rentalDate())) ret = p.rentalDate();
                    rentalsService.returnBook(rental.getId(), ret);
                } else {
                    activeRentalByBook.put(bookId, rental.getId());
                    activeStartByBook.put(bookId, p.rentalDate());
                }
            } catch (RuntimeException ex) {
                log.warn("[seed] rental conflict for book {} skipped: {}", bookId, ex.getMessage());
            }
        }

        return created;
    }

    private record Name(String first, String last) {}

    // DataFaker's pl locale only ships masculine surnames. Inflect them for
    // feminine first names so we don't produce mismatched pairs like
    // "Agata Kowalski" instead of "Agata Kowalska".
    private static Name polishName(Faker faker) {
        String first = faker.name().firstName();
        String last = faker.name().lastName();
        if (first.endsWith("a")) {
            last = feminizeSurname(last);
        }
        return new Name(first, last);
    }

    private static String feminizeSurname(String surname) {
        if (surname.endsWith("ski") || surname.endsWith("cki") || surname.endsWith("dzki")) {
            return surname.substring(0, surname.length() - 1) + "a";
        }
        return surname;
    }

    private static int weightedPick(double[] weights, Random rnd) {
        double total = 0.0;
        for (double w : weights) total += w;
        double pick = rnd.nextDouble() * total;
        double acc = 0.0;
        for (int i = 0; i < weights.length; i++) {
            acc += weights[i];
            if (pick < acc) return i;
        }
        return weights.length - 1;
    }
}
