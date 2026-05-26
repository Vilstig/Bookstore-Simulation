package pl.edu.pwr.ztw.books.services;

import org.springframework.stereotype.Service;
import pl.edu.pwr.ztw.books.api.ConflictException;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.models.Book;
import pl.edu.pwr.ztw.books.repositories.BookRepository;
import pl.edu.pwr.ztw.books.repositories.RentalRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class BooksService implements IBooksService {
    private final BookRepository bookRepository;
    private final RentalRepository rentalRepository;

    public BooksService(BookRepository bookRepository, RentalRepository rentalRepository) {
        this.bookRepository = bookRepository;
        this.rentalRepository = rentalRepository;
    }

    @Override
    public List<Book> getBooks(String search) {
        if (search != null && !search.isBlank()) {
            return bookRepository.searchByDeletedAtIsNull(search);
        }
        return bookRepository.findByDeletedAtIsNullOrderByTitleAsc();
    }

    @Override
    public List<Book> getFreeBooks(String search) {
        if (search != null && !search.isBlank()) {
            return bookRepository.searchFreeBooks(search);
        }
        return bookRepository.findFreeBooks();
    }

    @Override
    public Book getBook(String id) {
        return bookRepository.findByIdAndDeletedAtIsNull(id).orElse(null);
    }

    @Override
    public Book addBook(Book book) {
        book.setId(UUID.randomUUID().toString());
        return bookRepository.save(book);
    }

    @Override
    public Book deleteBook(String id) {
        Book existing = getBook(id);
        if (existing == null) {
            throw new ResourceNotFoundException("Book not found");
        }

        if (rentalRepository.existsByBookIdAndReturnDateIsNull(id)) {
            throw new ConflictException("Cannot delete book with active rentals");
        }

        existing.setDeletedAt(LocalDateTime.now());
        return bookRepository.save(existing);
    }

    @Override
    public Book updateBook(Book book) {
        Book existing = getBook(book.getId());
        if (existing == null) {
            throw new ResourceNotFoundException("Book not found");
        }

        existing.setTitle(book.getTitle());
        existing.setAuthor(book.getAuthor());
        existing.setPages(book.getPages());
        return bookRepository.save(existing);
    }
}
