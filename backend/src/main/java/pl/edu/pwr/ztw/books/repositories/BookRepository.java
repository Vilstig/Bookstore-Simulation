package pl.edu.pwr.ztw.books.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.edu.pwr.ztw.books.models.Book;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, String> {

    Optional<Book> findByIdAndDeletedAtIsNull(String id);

    List<Book> findByDeletedAtIsNullOrderByTitleAsc();

    @Query("SELECT b FROM Book b LEFT JOIN b.author a WHERE b.deletedAt IS NULL " +
           "AND (LOWER(b.title) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(a.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(a.surname) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(CONCAT(a.name, ' ', a.surname)) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY b.title ASC")
    List<Book> searchByDeletedAtIsNull(@Param("q") String query);

    boolean existsByAuthorIdAndDeletedAtIsNull(String authorId);

    @Query("SELECT b FROM Book b WHERE b.deletedAt IS NULL " +
           "AND b.id NOT IN (SELECT r.book.id FROM Rental r WHERE r.returnDate IS NULL) " +
           "ORDER BY b.title ASC")
    List<Book> findFreeBooks();

    @Query("SELECT b FROM Book b LEFT JOIN b.author a WHERE b.deletedAt IS NULL " +
           "AND b.id NOT IN (SELECT r.book.id FROM Rental r WHERE r.returnDate IS NULL) " +
           "AND (LOWER(b.title) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(a.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(a.surname) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(CONCAT(a.name, ' ', a.surname)) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY b.title ASC")
    List<Book> searchFreeBooks(@Param("q") String query);
}
