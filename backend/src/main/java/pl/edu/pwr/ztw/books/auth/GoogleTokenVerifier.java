package pl.edu.pwr.ztw.books.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.util.Collections;

/**
 * Verifies Google ID tokens against the configured OAuth client ID.
 */
@Component
public class GoogleTokenVerifier {

    private final GoogleIdTokenVerifier verifier;
    private final boolean configured;

    public GoogleTokenVerifier(@Value("${google.oauth.client-id:}") String clientId) {
        String trimmed = clientId == null ? "" : clientId.trim();
        this.configured = !trimmed.isBlank();
        if (this.configured) {
            this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                    .setAudience(Collections.singletonList(trimmed))
                    .build();
        } else {
            this.verifier = null;
        }
    }

    /**
     * Returns the verified payload. Throws {@link IllegalArgumentException} when the token is
     * invalid (bad signature, wrong audience, expired, etc.).
     */
    public GoogleIdToken.Payload verify(String idToken) {
        if (!configured) {
            throw new IllegalStateException("Google OAuth client id is not configured (set google.oauth.client-id).");
        }
        if (idToken == null || idToken.isBlank()) {
            throw new IllegalArgumentException("Google ID token is missing");
        }
        try {
            GoogleIdToken token = verifier.verify(idToken);
            if (token == null) {
                throw new IllegalArgumentException("Invalid Google ID token");
            }
            return token.getPayload();
        } catch (GeneralSecurityException | java.io.IOException ex) {
            throw new IllegalArgumentException("Failed to verify Google ID token: " + ex.getMessage());
        }
    }
}
