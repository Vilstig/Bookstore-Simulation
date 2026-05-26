package pl.edu.pwr.ztw.books.services;

import pl.edu.pwr.ztw.books.models.Role;
import pl.edu.pwr.ztw.books.models.User;

import java.util.List;
import java.util.Optional;

public interface IUsersService {
    Optional<User> findByGoogleId(String googleId);

    Optional<User> findByEmail(String email);

    User getOrCreate(String googleId, String email, String name, String pictureUrl);

    User getById(String id);

    List<User> getUsers(String search);

    User updateRole(String id, Role role);
}
