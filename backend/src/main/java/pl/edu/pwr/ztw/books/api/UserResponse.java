package pl.edu.pwr.ztw.books.api;

import pl.edu.pwr.ztw.books.models.Role;
import pl.edu.pwr.ztw.books.models.User;

import java.time.LocalDateTime;

public record UserResponse(
        String id,
        String email,
        String name,
        String pictureUrl,
        Role role,
        LocalDateTime createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getPictureUrl(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
