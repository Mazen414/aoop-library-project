package com.library.factory;

import com.library.model.item.Book;
import com.library.model.item.Dvd;
import com.library.model.item.Magazine;
import com.library.util.Validation;

/**
 * Concrete factory responsible for creating {@link Book}, {@link Dvd}, and {@link Magazine}
 * instances with type-safe methods and deterministic ID generation via an injected {@link IdGenerator}.
 */
public final class LibraryItemFactory {

    private final IdGenerator idGenerator;

    public LibraryItemFactory(IdGenerator idGenerator) {
        this.idGenerator = Validation.requireNonNull(idGenerator, "idGenerator");
    }

    public Book createBook(String title, String author, String isbn) {
        String validTitle = Validation.requireNonBlank(title, "title");
        String validAuthor = Validation.requireNonBlank(author, "author");
        String validIsbn = Validation.requireNonBlank(isbn, "isbn");
        return new Book(idGenerator.nextId(), validTitle, validAuthor, validIsbn);
    }

    public Dvd createDvd(String title, String director, int durationMinutes) {
        String validTitle = Validation.requireNonBlank(title, "title");
        String validDirector = Validation.requireNonBlank(director, "director");
        int validDuration = Validation.requirePositive(durationMinutes, "durationMinutes");
        return new Dvd(idGenerator.nextId(), validTitle, validDirector, validDuration);
    }

    public Magazine createMagazine(String title, int issueNumber, String publisher) {
        String validTitle = Validation.requireNonBlank(title, "title");
        int validIssue = Validation.requirePositive(issueNumber, "issueNumber");
        String validPublisher = Validation.requireNonBlank(publisher, "publisher");
        return new Magazine(idGenerator.nextId(), validTitle, validIssue, validPublisher);
    }
}
