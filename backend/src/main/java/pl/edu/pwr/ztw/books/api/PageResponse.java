package pl.edu.pwr.ztw.books.api;

import java.util.List;

public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponse<T> of(List<T> allItems, int page, int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("Page size must be greater than 0");
        }
        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be negative");
        }

        int totalElements = allItems.size();
        int totalPages = (int) Math.ceil((double) totalElements / size);

        int fromIndex = Math.min(page * size, totalElements);
        int toIndex   = Math.min(fromIndex + size, totalElements);

        return new PageResponse<>(
                allItems.subList(fromIndex, toIndex),
                page,
                size,
                totalElements,
                totalPages
        );
    }
}
