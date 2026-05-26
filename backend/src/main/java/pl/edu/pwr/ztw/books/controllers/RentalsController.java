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
import pl.edu.pwr.ztw.books.api.RentalCreateRequest;
import pl.edu.pwr.ztw.books.services.IRentalsService;
import pl.edu.pwr.ztw.books.models.Rental;

@RestController
@RequestMapping("/rentals")
@Validated
@PreAuthorize("hasAnyRole('EMPLOYEE','ADMIN')")
public class RentalsController {

    private final IRentalsService rentalsService;

    public RentalsController(IRentalsService rentalsService) {
        this.rentalsService = rentalsService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<Rental>> getAllRentals(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 200) String search
    ) {
        return ResponseEntity.ok(PageResponse.of(rentalsService.getAllRentals(search), page, size));
    }

    @PostMapping
    public ResponseEntity<Rental> rentBook(@Valid @RequestBody RentalCreateRequest request) {
        Rental rental = rentalsService.rentBook(request.bookId(), request.readerId(), request.rentalDate());
        return ResponseEntity.status(HttpStatus.CREATED).body(rental);
    }

    // DELETE /rentals/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Rental> returnBook(@PathVariable("id") String id) {
        Rental returned = rentalsService.returnBook(id);
        return ResponseEntity.ok(returned);
    }
}