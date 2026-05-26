package pl.edu.pwr.ztw.books.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.edu.pwr.ztw.books.models.Author;

import java.util.List;
import java.util.Optional;

public interface AuthorRepository extends JpaRepository<Author, String> {

    Optional<Author> findByIdAndDeletedAtIsNull(String id);

    List<Author> findByDeletedAtIsNullOrderBySurnameAscNameAsc();

    @Query("SELECT a FROM Author a WHERE a.deletedAt IS NULL " +
           "AND (LOWER(a.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(a.surname) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(CONCAT(a.name, ' ', a.surname)) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY a.surname ASC, a.name ASC")
    List<Author> searchByDeletedAtIsNull(@Param("q") String query);
}
