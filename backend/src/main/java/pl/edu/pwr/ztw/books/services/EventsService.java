package pl.edu.pwr.ztw.books.services;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import pl.edu.pwr.ztw.books.api.UserEventRequest;
import pl.edu.pwr.ztw.books.api.UserEventResponse;
import pl.edu.pwr.ztw.books.models.User;
import pl.edu.pwr.ztw.books.models.UserEvent;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

@Service
public class EventsService implements IEventsService {

    private static final int BUFFER_CAP = 1000;

    private final ArrayDeque<UserEvent> buffer = new ArrayDeque<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    @Override
    public void record(UserEventRequest req, User actor) {
        UserEvent ev = new UserEvent(
                UUID.randomUUID().toString(),
                Instant.now(),
                actor != null ? actor.getId() : null,
                actor != null ? actor.getEmail() : null,
                req.type(),
                req.route(),
                req.target(),
                req.meta()
        );

        synchronized (buffer) {
            buffer.addLast(ev);
            while (buffer.size() > BUFFER_CAP) {
                buffer.removeFirst();
            }
        }

        UserEventResponse payload = UserEventResponse.from(ev);
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("event").data(payload));
            } catch (Exception e) {
                try {
                    emitter.completeWithError(e);
                } catch (Exception ignored) {
                    // emitter may already be completed
                }
                emitters.remove(emitter);
            }
        }
    }

    @Override
    public void subscribe(SseEmitter emitter) {
        emitters.add(emitter);
        // onCompletion is the single source of truth for cleanup; onTimeout/onError
        // call complete() (or completeWithError) which then triggers onCompletion.
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(emitter::complete);
        emitter.onError(ex -> emitters.remove(emitter));
    }

    @Override
    public List<UserEvent> recent(int limit, Instant before) {
        List<UserEvent> snapshot;
        synchronized (buffer) {
            snapshot = new ArrayList<>(buffer);
        }
        Collections.reverse(snapshot);
        Stream<UserEvent> stream = snapshot.stream();
        if (before != null) {
            stream = stream.filter(e -> e.timestamp().isBefore(before));
        }
        return stream.limit(limit).toList();
    }
}
