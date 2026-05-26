package pl.edu.pwr.ztw.books.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.edu.pwr.ztw.books.models.Rental;

import java.util.List;

public interface RentalRepository extends JpaRepository<Rental, String> {

    boolean existsByBookIdAndReturnDateIsNull(String bookId);

    boolean existsByReaderIdAndReturnDateIsNull(String readerId);

    @Query("SELECT r FROM Rental r " +
           "LEFT JOIN r.book b LEFT JOIN b.author a LEFT JOIN r.reader rd " +
           "ORDER BY r.rentalDate DESC NULLS LAST")
    List<Rental> findAllSorted();

    @Query("SELECT r FROM Rental r " +
           "LEFT JOIN r.book b LEFT JOIN b.author a LEFT JOIN r.reader rd " +
           "WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(a.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(a.surname) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(CONCAT(a.name, ' ', a.surname)) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(rd.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(rd.surname) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR LOWER(CONCAT(rd.name, ' ', rd.surname)) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "  OR CAST(r.rentalDate AS string) LIKE CONCAT('%', :q, '%') " +
           "  OR CAST(r.returnDate AS string) LIKE CONCAT('%', :q, '%') " +
           "ORDER BY r.rentalDate DESC NULLS LAST")
    List<Rental> searchAllSorted(@Param("q") String query);
}
