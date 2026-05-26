package pl.edu.pwr.ztw.books.models;

import java.time.LocalDate;

public enum Period {
    TODAY,
    LAST_WEEK,
    LAST_MONTH,
    LAST_YEAR,
    TOTAL;

    /**
     * Inclusive lower bound for rentals in this period, or null when no lower bound applies.
     */
    public LocalDate startDate(LocalDate today) {
        return switch (this) {
            case TODAY -> today;
            case LAST_WEEK -> today.minusDays(7);
            case LAST_MONTH -> today.minusMonths(1);
            case LAST_YEAR -> today.minusYears(1);
            case TOTAL -> null;
        };
    }
}
