package pl.edu.pwr.ztw.books.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.models.Role;
import pl.edu.pwr.ztw.books.models.User;
import pl.edu.pwr.ztw.books.repositories.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UsersService implements IUsersService {

    private final UserRepository userRepository;
    private final String defaultAdminEmail;

    public UsersService(UserRepository userRepository,
                        @Value("${app.admin.default-email:}") String defaultAdminEmail) {
        this.userRepository = userRepository;
        this.defaultAdminEmail = defaultAdminEmail == null ? "" : defaultAdminEmail.trim();
    }

    @Override
    public Optional<User> findByGoogleId(String googleId) {
        return userRepository.findByGoogleId(googleId);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(email);
    }

    @Override
    public User getOrCreate(String googleId, String email, String name, String pictureUrl) {
        Optional<User> existing = findByGoogleId(googleId);
        User user;
        if (existing.isPresent()) {
            user = existing.get();
            user.setEmail(email);
            user.setName(name);
            user.setPictureUrl(pictureUrl);
        } else {
            user = new User(
                    UUID.randomUUID().toString(),
                    googleId,
                    email,
                    name,
                    pictureUrl,
                    Role.BASIC,
                    LocalDateTime.now()
            );
        }

        if (!defaultAdminEmail.isBlank()
                && email != null
                && email.equalsIgnoreCase(defaultAdminEmail)
                && user.getRole() != Role.ADMIN) {
            user.setRole(Role.ADMIN);
        }

        return userRepository.save(user);
    }

    @Override
    public User getById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Override
    public List<User> getUsers(String search) {
        if (search != null && !search.isBlank()) {
            return userRepository.searchUsers(search);
        }
        return userRepository.findAllByOrderByEmailAsc();
    }

    @Override
    public User updateRole(String id, Role role) {
        User user = getById(id);
        user.setRole(role);
        return userRepository.save(user);
    }
}
