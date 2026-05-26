package pl.edu.pwr.ztw.books.api;

import pl.edu.pwr.ztw.books.models.UserEvent;

import java.time.Instant;
import java.util.Map;

public record UserEventResponse(
        String id,
        Instant timestamp,
        String userId,
        String userEmail,
        String type,
        String route,
        String target,
        Map<String, Object> meta
) {
    public static UserEventResponse from(UserEvent ev) {
        return new UserEventResponse(
                ev.id(),
                ev.timestamp(),
                ev.userId(),
                ev.userEmail(),
                ev.type(),
                ev.route(),
                ev.target(),
                ev.meta()
        );
    }
}
