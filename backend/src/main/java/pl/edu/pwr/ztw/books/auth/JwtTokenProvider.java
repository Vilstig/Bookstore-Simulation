package pl.edu.pwr.ztw.books.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pl.edu.pwr.ztw.books.models.User;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Component
public class JwtTokenProvider {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);

    public static final String TYP_ACCESS = "access";
    public static final String TYP_REFRESH = "refresh";

    private final SecretKey signingKey;
    private final long accessExpirationMinutes;
    private final long refreshExpirationMinutes;

    public JwtTokenProvider(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-minutes:15}") long accessExpirationMinutes,
            @Value("${app.jwt.refresh-expiration-minutes:20160}") long refreshExpirationMinutes
    ) {
        this.accessExpirationMinutes = accessExpirationMinutes;
        this.refreshExpirationMinutes = refreshExpirationMinutes;
        String trimmed = secret == null ? "" : secret.trim();
        if (trimmed.isBlank()) {
            // Generate-and-warn for the no-DB demo context.
            SecretKey generated = Jwts.SIG.HS256.key().build();
            log.warn("app.jwt.secret is not configured; generated an in-memory HS256 key. " +
                    "Issued tokens will become invalid on every restart. " +
                    "Set APP_JWT_SECRET to a stable value (>= 32 bytes) for persistent sessions.");
            this.signingKey = generated;
        } else {
            byte[] bytes = trimmed.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) {
                throw new IllegalStateException(
                        "app.jwt.secret must be at least 32 bytes for HS256 (got " + bytes.length + ")."
                );
            }
            this.signingKey = Keys.hmacShaKeyFor(bytes);
        }
    }

    public String issueAccess(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plus(accessExpirationMinutes, ChronoUnit.MINUTES);
        return Jwts.builder()
                .subject(user.getId())
                .claim("typ", TYP_ACCESS)
                .claim("email", user.getEmail())
                .claim("role", user.getRole() == null ? null : user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public String issueRefresh(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plus(refreshExpirationMinutes, ChronoUnit.MINUTES);
        // Refresh tokens carry only the bare minimum: subject + typ. Email and
        // role are looked up fresh on each refresh so a role change while the
        // refresh is in flight takes effect on the next access token.
        return Jwts.builder()
                .subject(user.getId())
                .claim("typ", TYP_REFRESH)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public Jws<Claims> parse(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token);
    }
}
