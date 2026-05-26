package pl.edu.pwr.ztw.books.controllers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import pl.edu.pwr.ztw.books.api.UserEventRequest;
import pl.edu.pwr.ztw.books.api.UserEventResponse;
import pl.edu.pwr.ztw.books.models.User;
import pl.edu.pwr.ztw.books.ratelimit.Policy;
import pl.edu.pwr.ztw.books.ratelimit.RateLimit;
import pl.edu.pwr.ztw.books.services.IEventsService;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/events")
@Validated
public class EventsController {

    private static final long SSE_TIMEOUT_MS = 30L * 60 * 1000;

    private final IEventsService eventsService;

    public EventsController(IEventsService eventsService) {
        this.eventsService = eventsService;
    }

    @PostMapping
    @RateLimit(Policy.EVENTS_POST)
    public ResponseEntity<Void> postEvent(@Valid @RequestBody UserEventRequest request,
                                          @AuthenticationPrincipal User actor) {
        eventsService.record(request, actor);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/recent")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserEventResponse>> getRecent(
            @RequestParam(name = "limit", defaultValue = "50") @Min(1) @Max(500) int limit,
            @RequestParam(name = "before", required = false) Instant before) {
        List<UserEventResponse> body = eventsService.recent(limit, before).stream()
                .map(UserEventResponse::from)
                .toList();
        return ResponseEntity.ok(body);
    }

    @GetMapping("/stream")
    @PreAuthorize("hasRole('ADMIN')")
    public SseEmitter stream() {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        try {
            emitter.send(SseEmitter.event().name("connected").data(Map.of("ok", true)));
        } catch (IOException e) {
            emitter.completeWithError(e);
            return emitter;
        }
        eventsService.subscribe(emitter);
        return emitter;
    }
}
