package pl.edu.pwr.ztw.books.controllers;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.edu.pwr.ztw.books.api.MonthlyBucketResponse;
import pl.edu.pwr.ztw.books.api.RentalsStatusResponse;
import pl.edu.pwr.ztw.books.api.StatsSummaryResponse;
import pl.edu.pwr.ztw.books.api.TopAuthorResponse;
import pl.edu.pwr.ztw.books.api.TopBookResponse;
import pl.edu.pwr.ztw.books.api.TopReaderResponse;
import pl.edu.pwr.ztw.books.models.Period;
import pl.edu.pwr.ztw.books.services.IStatsService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/stats")
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class StatsController {

    private final IStatsService statsService;

    public StatsController(IStatsService statsService) {
        this.statsService = statsService;
    }

    private static LocalDate resolveToday(LocalDate today) {
        return today != null ? today : LocalDate.now();
    }

    @GetMapping("/summary")
    public ResponseEntity<StatsSummaryResponse> getSummary(
            @RequestParam(name = "period", defaultValue = "TOTAL") Period period,
            @RequestParam(name = "today", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return ResponseEntity.ok(statsService.getSummary(period, resolveToday(today)));
    }

    @GetMapping("/top-books")
    public ResponseEntity<List<TopBookResponse>> getTopBooks(
            @RequestParam(name = "limit", defaultValue = "10") @Min(1) @Max(100) int limit,
            @RequestParam(name = "period", defaultValue = "TOTAL") Period period,
            @RequestParam(name = "today", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return ResponseEntity.ok(statsService.getTopBooks(limit, period, resolveToday(today)));
    }

    @GetMapping("/top-authors")
    public ResponseEntity<List<TopAuthorResponse>> getTopAuthors(
            @RequestParam(name = "limit", defaultValue = "10") @Min(1) @Max(100) int limit,
            @RequestParam(name = "period", defaultValue = "TOTAL") Period period,
            @RequestParam(name = "today", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return ResponseEntity.ok(statsService.getTopAuthors(limit, period, resolveToday(today)));
    }

    @GetMapping("/top-readers")
    public ResponseEntity<List<TopReaderResponse>> getTopReaders(
            @RequestParam(name = "limit", defaultValue = "10") @Min(1) @Max(100) int limit,
            @RequestParam(name = "period", defaultValue = "TOTAL") Period period,
            @RequestParam(name = "today", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return ResponseEntity.ok(statsService.getTopReaders(limit, period, resolveToday(today)));
    }

    @GetMapping("/rentals-by-month")
    public ResponseEntity<List<MonthlyBucketResponse>> getRentalsByMonth(
            @RequestParam(name = "today", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return ResponseEntity.ok(statsService.getRentalsByMonth(resolveToday(today)));
    }

    @GetMapping("/rentals-status")
    public ResponseEntity<RentalsStatusResponse> getRentalsStatus(
            @RequestParam(name = "period", defaultValue = "TOTAL") Period period,
            @RequestParam(name = "today", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return ResponseEntity.ok(statsService.getRentalsStatus(period, resolveToday(today)));
    }
}
