package pl.edu.pwr.ztw.books.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pl.edu.pwr.ztw.books.models.User;
import pl.edu.pwr.ztw.books.services.IUsersService;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider tokenProvider;
    private final IUsersService usersService;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider, IUsersService usersService) {
        this.tokenProvider = tokenProvider;
        this.usersService = usersService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            try {
                Jws<Claims> parsed = tokenProvider.parse(token);
                // Refresh tokens are not valid for resource access — they only
                // unlock the /auth/refresh endpoint, which doesn't go through
                // this filter (it's permitAll'd and parses manually).
                // The typ != null guard is deliberate: tokens minted before the
                // access/refresh split don't carry typ and must keep working
                // until they expire. Don't tighten this without a flag day.
                String typ = parsed.getPayload().get("typ", String.class);
                if (typ != null && !JwtTokenProvider.TYP_ACCESS.equals(typ)) {
                    filterChain.doFilter(request, response);
                    return;
                }
                String userId = parsed.getPayload().getSubject();
                if (userId != null && !userId.isBlank()) {
                    User user;
                    try {
                        user = usersService.getById(userId);
                    } catch (RuntimeException notFound) {
                        user = null;
                    }
                    if (user != null && user.getRole() != null) {
                        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
                        UsernamePasswordAuthenticationToken auth =
                                new UsernamePasswordAuthenticationToken(user, null, authorities);
                        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                }
            } catch (Exception ex) {
                // Swallow — let downstream security reject the request as anonymous.
            }
        }
        filterChain.doFilter(request, response);
    }
}
