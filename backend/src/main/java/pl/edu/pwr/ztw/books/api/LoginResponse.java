package pl.edu.pwr.ztw.books.api;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        UserResponse user
) {
}
