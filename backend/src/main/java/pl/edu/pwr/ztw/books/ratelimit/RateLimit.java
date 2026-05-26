package pl.edu.pwr.ztw.books.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Overrides the default GET-vs-non-GET rate-limit policy for a specific
 * controller method. Read by {@link RateLimitInterceptor} via reflection.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    Policy value();
}
