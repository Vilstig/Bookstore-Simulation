package pl.edu.pwr.ztw.books.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.edu.pwr.ztw.books.models.Reader;

import java.util.List;
import java.util.Optional;

public interface ReaderRepository extends JpaRepository<Reader, String> {

    Optional<Reader> findByIdAndDeletedAtIsNull(String id);

    List<Reader> findByDeletedAtIsNullOrderBySurnameAscNameAsc();

    @Query("SELECT r FROM Reader r WHERE r.deletedAt IS NULL " +
           "AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(r.surname) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(CONCAT(r.name, ' ', r.surname)) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "ORDER BY r.surname ASC, r.name ASC")
    List<Reader> searchByDeletedAtIsNull(@Param("q") String query);
}
