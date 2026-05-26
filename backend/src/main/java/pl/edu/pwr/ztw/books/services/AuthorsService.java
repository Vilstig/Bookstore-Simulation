package pl.edu.pwr.ztw.books.services;

import org.springframework.stereotype.Service;
import pl.edu.pwr.ztw.books.api.ConflictException;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.models.Author;
import pl.edu.pwr.ztw.books.repositories.AuthorRepository;
import pl.edu.pwr.ztw.books.repositories.BookRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AuthorsService implements IAuthorsService {
    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;

    public AuthorsService(AuthorRepository authorRepository, BookRepository bookRepository) {
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
    }

    @Override
    public List<Author> getAuthors(String search) {
        if (search != null && !search.isBlank()) {
            return authorRepository.searchByDeletedAtIsNull(search);
        }
        return authorRepository.findByDeletedAtIsNullOrderBySurnameAscNameAsc();
    }

    @Override
    public Author getAuthor(String id) {
        return authorRepository.findByIdAndDeletedAtIsNull(id).orElse(null);
    }

    @Override
    public Author addAuthor(Author author) {
        author.setId(UUID.randomUUID().toString());
        return authorRepository.save(author);
    }

    @Override
    public Author updateAuthor(Author updatedAuthor) {
        Author existing = getAuthor(updatedAuthor.getId());
        if (existing == null) {
            throw new ResourceNotFoundException("Author not found");
        }

        existing.setName(updatedAuthor.getName());
        existing.setSurname(updatedAuthor.getSurname());
        return authorRepository.save(existing);
    }

    @Override
    public Author deleteAuthor(String id) {
        Author existing = getAuthor(id);
        if (existing == null) {
            throw new ResourceNotFoundException("Author not found");
        }

        if (bookRepository.existsByAuthorIdAndDeletedAtIsNull(id)) {
            throw new ConflictException("Cannot delete author with associated books");
        }

        existing.setDeletedAt(LocalDateTime.now());
        return authorRepository.save(existing);
    }
}
