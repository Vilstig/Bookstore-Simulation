package pl.edu.pwr.ztw.books.services;

import pl.edu.pwr.ztw.books.models.Reader;
import java.util.List;

public interface IReadersService {
    List<Reader> getReaders(String search);

    Reader getReader(String id);

    Reader addReader(Reader reader);

    Reader updateReader(Reader reader);

    Reader deleteReader(String id);
}