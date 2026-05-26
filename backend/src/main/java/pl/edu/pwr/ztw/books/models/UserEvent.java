package pl.edu.pwr.ztw.books.models;

import java.time.Instant;
import java.util.Map;

public record UserEvent(
        String id,
        Instant timestamp,
        String userId,
        String userEmail,
        String type,
        String route,
        String target,
        Map<String, Object> meta
) {
}
