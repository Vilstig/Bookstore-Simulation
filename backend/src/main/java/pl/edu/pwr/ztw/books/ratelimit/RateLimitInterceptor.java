package pl.edu.pwr.ztw.books.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import pl.edu.pwr.ztw.books.api.ApiError;
import pl.edu.pwr.ztw.books.models.User;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    // spring-boot-starter-webmvc (Boot 4's split starters) doesn't auto-configure
    // an ObjectMapper bean, so build one locally — matches the pattern used in
    // SecurityConfig#apiErrorAuthenticationEntryPoint.
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        Policy policy = resolvePolicy(handlerMethod, request);
        String key = resolveKey(request, policy);
        Bucket bucket = buckets.computeIfAbsent(policy.name() + ":" + key, k -> newBucket(policy));

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (probe.isConsumed()) {
            return true;
        }

        long waitSeconds = Math.max(1, probe.getNanosToWaitForRefill() / 1_000_000_000L);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(waitSeconds));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiError body = ApiError.of(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                "Too Many Requests",
                "Rate limit exceeded; retry after " + waitSeconds + "s",
                request.getRequestURI()
        );
        objectMapper.writeValue(response.getOutputStream(), body);
        return false;
    }

    private Policy resolvePolicy(HandlerMethod handler, HttpServletRequest request) {
        RateLimit explicit = handler.getMethodAnnotation(RateLimit.class);
        if (explicit != null) return explicit.value();
        String uri = request.getRequestURI();
        if (uri.startsWith("/actuator/")) return Policy.HEALTH;
        if (uri.startsWith("/auth/")) return Policy.AUTH;
        return "GET".equals(request.getMethod()) ? Policy.READS : Policy.WRITES;
    }

    private String resolveKey(HttpServletRequest request, Policy policy) {
        // AUTH and HEALTH are anonymous by definition — always key by IP. Other
        // policies prefer the authenticated user id and fall back to IP only
        // when the request is anonymous (unusual outside /auth/**).
        if (policy != Policy.AUTH && policy != Policy.HEALTH) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user) {
                return "user:" + user.getId();
            }
        }
        return "ip:" + request.getRemoteAddr();
    }

    private static Bucket newBucket(Policy policy) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(policy.capacity())
                .refillGreedy(policy.capacity(), policy.period())
                .build();
        return Bucket.builder().addLimit(limit).build();
    }
}
