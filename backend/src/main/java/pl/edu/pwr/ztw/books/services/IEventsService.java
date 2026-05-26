package pl.edu.pwr.ztw.books.services;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import pl.edu.pwr.ztw.books.api.UserEventRequest;
import pl.edu.pwr.ztw.books.models.User;
import pl.edu.pwr.ztw.books.models.UserEvent;

import java.time.Instant;
import java.util.List;

public interface IEventsService {

    void record(UserEventRequest req, User actor);

    void subscribe(SseEmitter emitter);

    List<UserEvent> recent(int limit, Instant before);
}
