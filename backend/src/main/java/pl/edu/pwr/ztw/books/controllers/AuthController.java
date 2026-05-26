package pl.edu.pwr.ztw.books.controllers;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.edu.pwr.ztw.books.api.GoogleLoginRequest;
import pl.edu.pwr.ztw.books.api.LoginResponse;
import pl.edu.pwr.ztw.books.api.RefreshRequest;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.api.UserResponse;
import pl.edu.pwr.ztw.books.auth.GoogleTokenVerifier;
import pl.edu.pwr.ztw.books.auth.JwtTokenProvider;
import pl.edu.pwr.ztw.books.models.User;
import pl.edu.pwr.ztw.books.ratelimit.Policy;
import pl.edu.pwr.ztw.books.ratelimit.RateLimit;
import pl.edu.pwr.ztw.books.services.IUsersService;

@RestController
@RequestMapping("/auth")
@Validated
public class AuthController {

    private final GoogleTokenVerifier googleTokenVerifier;
    private final JwtTokenProvider jwtTokenProvider;
    private final IUsersService usersService;

    public AuthController(GoogleTokenVerifier googleTokenVerifier,
                          JwtTokenProvider jwtTokenProvider,
                          IUsersService usersService) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.jwtTokenProvider = jwtTokenProvider;
        this.usersService = usersService;
    }

    @PostMapping("/google")
    @RateLimit(Policy.AUTH)
    public ResponseEntity<LoginResponse> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        GoogleIdToken.Payload payload;
        try {
            payload = googleTokenVerifier.verify(request.idToken());
        } catch (IllegalArgumentException ex) {
            throw new BadCredentialsException(ex.getMessage());
        }

        Boolean emailVerified = payload.getEmailVerified();
        if (emailVerified == null || !emailVerified) {
            throw new BadCredentialsException("Google account email is not verified");
        }

        String googleId = payload.getSubject();
        String email = payload.getEmail();
        String name = (String) payload.get("name");
        String pictureUrl = (String) payload.get("picture");

        if (googleId == null || googleId.isBlank() || email == null || email.isBlank()) {
            throw new BadCredentialsException("Google token is missing required claims");
        }

        User user = usersService.getOrCreate(googleId, email, name, pictureUrl);
        return ResponseEntity.ok(issueTokens(user));
    }

    @PostMapping("/refresh")
    @RateLimit(Policy.AUTH)
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        Jws<Claims> parsed;
        try {
            parsed = jwtTokenProvider.parse(request.refreshToken());
        } catch (Exception ex) {
            // Expired, malformed, signature mismatch, etc. — all 401.
            throw new BadCredentialsException("Refresh token invalid or expired");
        }
        if (!JwtTokenProvider.TYP_REFRESH.equals(parsed.getPayload().get("typ", String.class))) {
            throw new BadCredentialsException("Not a refresh token");
        }
        String userId = parsed.getPayload().getSubject();
        User user;
        try {
            user = usersService.getById(userId);
        } catch (ResourceNotFoundException ex) {
            throw new BadCredentialsException("Refresh token user no longer exists");
        }
        return ResponseEntity.ok(issueTokens(user));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal User user) {
        if (user == null) {
            throw new BadCredentialsException("Not authenticated");
        }
        return ResponseEntity.ok(UserResponse.from(user));
    }

    private LoginResponse issueTokens(User user) {
        String access = jwtTokenProvider.issueAccess(user);
        String refresh = jwtTokenProvider.issueRefresh(user);
        return new LoginResponse(access, refresh, UserResponse.from(user));
    }
}
