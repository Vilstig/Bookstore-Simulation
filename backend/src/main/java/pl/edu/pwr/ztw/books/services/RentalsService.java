package pl.edu.pwr.ztw.books.services;

import org.springframework.stereotype.Service;
import pl.edu.pwr.ztw.books.api.ConflictException;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.models.Book;
import pl.edu.pwr.ztw.books.models.Reader;
import pl.edu.pwr.ztw.books.models.Rental;
import pl.edu.pwr.ztw.books.repositories.RentalRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class RentalsService implements IRentalsService {
    private final RentalRepository rentalRepository;
    private final IBooksService booksService;
    private final IReadersService readersService;

    public RentalsService(RentalRepository rentalRepository,
                          IBooksService booksService,
                          IReadersService readersService) {
        this.rentalRepository = rentalRepository;
        this.booksService = booksService;
        this.readersService = readersService;
    }

    @Override
    public List<Rental> getAllRentals(String search) {
        if (search != null && !search.isBlank()) {
            return rentalRepository.searchAllSorted(search);
        }
        return rentalRepository.findAllSorted();
    }

    @Override
    public Rental rentBook(String bookId, String readerId, LocalDate rentalDate) {
        Book book = booksService.getBook(bookId);
        if (book == null) {
            throw new ResourceNotFoundException("Book not found");
        }

        Reader reader = readersService.getReader(readerId);
        if (reader == null) {
            throw new ResourceNotFoundException("Reader not found");
        }

        if (rentalRepository.existsByBookIdAndReturnDateIsNull(bookId)) {
            throw new ConflictException("Book is already rented");
        }

        Rental newRental = new Rental(UUID.randomUUID().toString(), book, reader, rentalDate);
        return rentalRepository.save(newRental);
    }

    @Override
    public Rental returnBook(String rentalId) {
        return returnBook(rentalId, LocalDate.now());
    }

    @Override
    public Rental returnBook(String rentalId, LocalDate returnDate) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental not found."));

        if (rental.getReturnDate() != null) {
            throw new ConflictException("Book has already been returned");
        }

        rental.setReturnDate(returnDate);
        return rentalRepository.save(rental);
    }
}
