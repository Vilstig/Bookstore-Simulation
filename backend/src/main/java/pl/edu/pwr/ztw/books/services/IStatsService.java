package pl.edu.pwr.ztw.books.services;

import pl.edu.pwr.ztw.books.api.MonthlyBucketResponse;
import pl.edu.pwr.ztw.books.api.RentalsStatusResponse;
import pl.edu.pwr.ztw.books.api.StatsSummaryResponse;
import pl.edu.pwr.ztw.books.api.TopAuthorResponse;
import pl.edu.pwr.ztw.books.api.TopBookResponse;
import pl.edu.pwr.ztw.books.api.TopReaderResponse;
import pl.edu.pwr.ztw.books.models.Period;

import java.time.LocalDate;
import java.util.List;

public interface IStatsService {
    StatsSummaryResponse getSummary(Period period, LocalDate today);

    List<TopBookResponse> getTopBooks(int limit, Period period, LocalDate today);

    List<TopAuthorResponse> getTopAuthors(int limit, Period period, LocalDate today);

    List<TopReaderResponse> getTopReaders(int limit, Period period, LocalDate today);

    List<MonthlyBucketResponse> getRentalsByMonth(LocalDate today);

    RentalsStatusResponse getRentalsStatus(Period period, LocalDate today);
}
