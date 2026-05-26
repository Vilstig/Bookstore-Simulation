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
import pl.edu.pwr.ztw.books.api.PageResponse;
import pl.edu.pwr.ztw.books.api.ReaderUpsertRequest;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.services.IReadersService;
import pl.edu.pwr.ztw.books.models.Reader;

@RestController
@RequestMapping("/readers")
@Validated
@PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
public class ReadersController {

    private final IReadersService readersService;

    public ReadersController(IReadersService readersService) {
        this.readersService = readersService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<Reader>> getReaders(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 200) String search
    ) {
        return ResponseEntity.ok(PageResponse.of(readersService.getReaders(search), page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Reader> getReader(@PathVariable("id") String id) {
        Reader reader = readersService.getReader(id);
        if (reader == null) {
            throw new ResourceNotFoundException("Reader not found");
        }

        return ResponseEntity.ok(reader);
    }

    @PostMapping
    public ResponseEntity<Reader> addReader(@Valid @RequestBody ReaderUpsertRequest request) {
        Reader reader = new Reader(null, request.name(), request.surname());
        Reader created = readersService.addReader(reader);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Reader> updateReader(@PathVariable("id") String id, @Valid @RequestBody ReaderUpsertRequest request) {
        Reader reader = new Reader(id, request.name(), request.surname());
        Reader updated = readersService.updateReader(reader);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Reader> deleteReader(@PathVariable("id") String id) {
        Reader deleted = readersService.deleteReader(id);
        return ResponseEntity.ok(deleted);
    }
}