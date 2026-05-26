package pl.edu.pwr.ztw.books.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import pl.edu.pwr.ztw.books.api.BookUpsertRequest;
import pl.edu.pwr.ztw.books.api.PageResponse;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.models.Author;
import pl.edu.pwr.ztw.books.services.IBooksService;
import pl.edu.pwr.ztw.books.models.Book;
import pl.edu.pwr.ztw.books.services.IAuthorsService;

@RestController
@RequestMapping("/books")
@Validated
public class BooksController {

    private final IBooksService booksService;
    private final IAuthorsService authorsService;

    public BooksController(IBooksService booksService, IAuthorsService authorsService) {
        this.booksService = booksService;
        this.authorsService = authorsService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BASIC','EMPLOYEE','ADMIN')")
    public ResponseEntity<PageResponse<Book>> getBooks(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 200) String search,
            @RequestParam(required = false) Boolean available
    ) {
        List<Book> books = Boolean.TRUE.equals(available)
                ? booksService.getFreeBooks(search)
                : booksService.getBooks(search);
        return ResponseEntity.ok(PageResponse.of(books, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BASIC','EMPLOYEE','ADMIN')")
    public ResponseEntity<Book> getBook(@PathVariable("id") String id){
        Book book = booksService.getBook(id);
        if (book == null) {
            throw new ResourceNotFoundException("Book not found");
        }

        return ResponseEntity.ok(book);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<Book> addBook(@Valid @RequestBody BookUpsertRequest request) {
        Author author = authorsService.getAuthor(request.authorId());
        if (author == null) {
            throw new ResourceNotFoundException("Author not found");
        }

        Book book = new Book(null, request.title(), author, request.pages());
        Book created = booksService.addBook(book);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<Book> updateBook(@PathVariable("id") String id, @Valid @RequestBody BookUpsertRequest request) {
        Author author = authorsService.getAuthor(request.authorId());
        if (author == null) {
            throw new ResourceNotFoundException("Author not found");
        }

        Book book = new Book(id, request.title(), author, request.pages());
        Book updated = booksService.updateBook(book);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<Book> deleteBook(@PathVariable("id") String id) {
        Book deleted = booksService.deleteBook(id);
        return ResponseEntity.ok(deleted);
    }
}
