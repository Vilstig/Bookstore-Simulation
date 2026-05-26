package pl.edu.pwr.ztw.books.services;

import org.springframework.stereotype.Service;
import pl.edu.pwr.ztw.books.api.ConflictException;
import pl.edu.pwr.ztw.books.api.ResourceNotFoundException;
import pl.edu.pwr.ztw.books.models.Reader;
import pl.edu.pwr.ztw.books.repositories.ReaderRepository;
import pl.edu.pwr.ztw.books.repositories.RentalRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReadersService implements IReadersService {
    private final ReaderRepository readerRepository;
    private final RentalRepository rentalRepository;

    public ReadersService(ReaderRepository readerRepository, RentalRepository rentalRepository) {
        this.readerRepository = readerRepository;
        this.rentalRepository = rentalRepository;
    }

    @Override
    public List<Reader> getReaders(String search) {
        if (search != null && !search.isBlank()) {
            return readerRepository.searchByDeletedAtIsNull(search);
        }
        return readerRepository.findByDeletedAtIsNullOrderBySurnameAscNameAsc();
    }

    @Override
    public Reader getReader(String id) {
        return readerRepository.findByIdAndDeletedAtIsNull(id).orElse(null);
    }

    @Override
    public Reader addReader(Reader reader) {
        reader.setId(UUID.randomUUID().toString());
        return readerRepository.save(reader);
    }

    @Override
    public Reader updateReader(Reader updatedReader) {
        Reader existing = getReader(updatedReader.getId());
        if (existing == null) {
            throw new ResourceNotFoundException("Reader not found");
        }

        existing.setName(updatedReader.getName());
        existing.setSurname(updatedReader.getSurname());
        return readerRepository.save(existing);
    }

    @Override
    public Reader deleteReader(String id) {
        Reader existing = getReader(id);
        if (existing == null) {
            throw new ResourceNotFoundException("Reader not found");
        }

        if (rentalRepository.existsByReaderIdAndReturnDateIsNull(id)) {
            throw new ConflictException("Cannot delete reader with active rentals");
        }

        existing.setDeletedAt(LocalDateTime.now());
        return readerRepository.save(existing);
    }
}
