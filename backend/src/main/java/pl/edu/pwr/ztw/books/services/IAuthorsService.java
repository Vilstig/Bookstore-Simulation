package pl.edu.pwr.ztw.books.services;

import pl.edu.pwr.ztw.books.models.Author;

import java.util.List;

public interface IAuthorsService {
    List<Author> getAuthors(String search);

    Author getAuthor(String id);

    Author addAuthor(Author author);

    Author updateAuthor(Author author);

    Author deleteAuthor(String id);
}
