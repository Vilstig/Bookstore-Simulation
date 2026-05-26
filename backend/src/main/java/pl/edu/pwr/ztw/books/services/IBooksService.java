package pl.edu.pwr.ztw.books.services;

import pl.edu.pwr.ztw.books.models.Book;

import java.util.List;

public interface IBooksService {
    List<Book> getBooks(String search);

    List<Book> getFreeBooks(String search);

    Book getBook(String id);

    Book addBook(Book book);

    Book deleteBook(String id);

    Book updateBook(Book book);
}
