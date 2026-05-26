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
import pl.edu.pwr.ztw.books.api.AuthorUpsertRequest;
import pl.edu.pwr.ztw.books.api.PageResponse;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.models.Author;
import pl.edu.pwr.ztw.books.services.IAuthorsService;

@RestController
@RequestMapping("/authors")
@Validated
public class AuthorsController {

    private final IAuthorsService authorsService;

    public AuthorsController(IAuthorsService authorsService) {
        this.authorsService = authorsService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BASIC','EMPLOYEE','ADMIN')")
    public ResponseEntity<PageResponse<Author>> getAuthors(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 200) String search
    ) {
        return ResponseEntity.ok(PageResponse.of(authorsService.getAuthors(search), page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BASIC','EMPLOYEE','ADMIN')")
    public ResponseEntity<Author> getAuthor(@PathVariable("id") String id) {
        Author author = authorsService.getAuthor(id);
        if (author == null) {
            throw new ResourceNotFoundException("Author not found");
        }

        return ResponseEntity.ok(author);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<Author> addAuthor(@Valid @RequestBody AuthorUpsertRequest request) {
        Author author = new Author(null, request.name(), request.surname());
        Author created = authorsService.addAuthor(author);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<Author> updateAuthor(@PathVariable("id") String id, @Valid @RequestBody AuthorUpsertRequest request) {
        Author author = new Author(id, request.name(), request.surname());
        Author updated = authorsService.updateAuthor(author);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
    public ResponseEntity<Author> deleteAuthor(@PathVariable("id") String id) {
        Author deleted = authorsService.deleteAuthor(id);
        return ResponseEntity.ok(deleted);
    }
}