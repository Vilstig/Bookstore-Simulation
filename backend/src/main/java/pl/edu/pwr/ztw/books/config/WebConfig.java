package pl.edu.pwr.ztw.books.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import pl.edu.pwr.ztw.books.logging.RequestLoggingInterceptor;
import pl.edu.pwr.ztw.books.ratelimit.RateLimitInterceptor;

import java.util.Arrays;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final RateLimitInterceptor rateLimitInterceptor;
    private final RequestLoggingInterceptor requestLoggingInterceptor;
    private final String[] allowedOrigins;

    public WebConfig(RateLimitInterceptor rateLimitInterceptor,
                     RequestLoggingInterceptor requestLoggingInterceptor,
                     @Value("${app.cors.allowed-origins}") String allowedOriginsCsv) {
        this.rateLimitInterceptor = rateLimitInterceptor;
        this.requestLoggingInterceptor = requestLoggingInterceptor;
        this.allowedOrigins = Arrays.stream(allowedOriginsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toArray(String[]::new);
        if (this.allowedOrigins.length == 0) {
            throw new IllegalStateException(
                    "app.cors.allowed-origins resolved to an empty list (raw value: \""
                            + allowedOriginsCsv
                            + "\"). Set APP_CORS_ALLOWED_ORIGINS to a comma-separated list of origins."
            );
        }
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(rateLimitInterceptor);
        registry.addInterceptor(requestLoggingInterceptor);
    }
}
