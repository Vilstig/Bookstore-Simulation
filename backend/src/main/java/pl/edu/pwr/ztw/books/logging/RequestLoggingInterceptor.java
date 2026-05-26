package pl.edu.pwr.ztw.books.logging;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import pl.edu.pwr.ztw.books.models.User;

@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingInterceptor.class);
    private static final String START_ATTR = "req.start";
    private static final String STREAM_PATH = "/events/stream";

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if (skip(req)) {
            return true;
        }
        // SSE connections last up to 30 minutes; logging at afterCompletion would
        // print a misleading "duration" minutes after the user actually opened
        // the stream. Log open as a one-shot event instead and skip the timing line.
        if (STREAM_PATH.equals(req.getRequestURI())) {
            log.info("[sse] open user={}", currentUser());
            return true;
        }
        req.setAttribute(START_ATTR, System.nanoTime());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        Object start = req.getAttribute(START_ATTR);
        if (start == null) {
            return; // skipped or SSE branch
        }
        long ms = (System.nanoTime() - (long) start) / 1_000_000L;
        String path = req.getQueryString() == null
                ? req.getRequestURI()
                : req.getRequestURI() + "?" + req.getQueryString();
        log.info("[req] {} {} {} ({}ms) user={}",
                req.getMethod(), path, res.getStatus(), ms, currentUser());
    }

    private static boolean skip(HttpServletRequest req) {
        return "OPTIONS".equals(req.getMethod())
                || req.getRequestURI().startsWith("/actuator/");
    }

    private static String currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof User u && u.getEmail() != null) {
            return u.getEmail();
        }
        return "anonymous";
    }
}
