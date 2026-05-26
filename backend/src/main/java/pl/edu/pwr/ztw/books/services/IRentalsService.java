package pl.edu.pwr.ztw.books.services;

import pl.edu.pwr.ztw.books.models.Rental;
import java.time.LocalDate;
import java.util.List;

public interface IRentalsService {
    List<Rental> getAllRentals(String search);

    Rental rentBook(String bookId, String readerId, LocalDate rentalDate);

    Rental returnBook(String rentalId);

    Rental returnBook(String rentalId, LocalDate returnDate);
}