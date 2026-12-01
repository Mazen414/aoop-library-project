package com.library.repository;

import com.library.exception.InvalidLibraryArgumentException;
import com.library.model.item.Book;
import com.library.model.item.Dvd;
import com.library.model.item.LibraryItem;
import com.library.model.item.Magazine;
import com.library.model.loan.Loan;
import com.library.model.patron.Faculty;
import com.library.model.patron.Patron;
import com.library.model.patron.Student;
import com.library.strategy.LinearFineStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepositoryTest {

    private static final LocalDate BORROW_DATE = LocalDate.of(2026, 7, 1);

    @Test
    void shouldSaveAndFindItemByIdInItemRepository() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();
        LibraryItem book = new Book("B-1", "Effective Java", "Joshua Bloch", "978-0134685991");

        // Act
        repository.save(book);
        Optional<LibraryItem> found = repository.findById("  B-1  ");

        // Assert
        assertEquals(Optional.of(book), found);
    }

    @Test
    void shouldReturnTrueWhenItemExistsByIdAndFalseWhenUnknown() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();
        repository.save(new Book("B-1", "Effective Java", "Joshua Bloch", "978-0134685991"));

        // Act & Assert
        assertTrue(repository.existsById("B-1"));
        assertFalse(repository.existsById("B-999"));
    }

    @Test
    void shouldOverwriteExistingEntryWhenSavingItemWithSameId() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();
        LibraryItem original = new Book("B-1", "Effective Java 2nd Ed", "Joshua Bloch", "978-0321356680");
        LibraryItem updated = new Book("B-1", "Effective Java 3rd Ed", "Joshua Bloch", "978-0134685991");
        repository.save(original);

        // Act
        repository.save(updated);

        // Assert
        assertEquals(Optional.of(updated), repository.findById("B-1"));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void shouldReturnAllSavedItemsInUnmodifiableInsertionOrderList() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();
        LibraryItem book = new Book("B-1", "Effective Java", "Joshua Bloch", "978-0134685991");
        LibraryItem dvd = new Dvd("D-1", "Inception", "Christopher Nolan", 148);
        repository.save(book);
        repository.save(dvd);

        // Act
        List<LibraryItem> allItems = repository.findAll();

        // Assert
        assertEquals(List.of(book, dvd), allItems);
        assertThrows(UnsupportedOperationException.class, () -> allItems.add(book));
    }

    @Test
    void shouldReturnEmptyOptionalWhenItemIdIsNotFound() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();

        // Act
        Optional<LibraryItem> missing = repository.findById("UNKNOWN");

        // Assert
        assertTrue(missing.isEmpty());
    }

    @Test
    void shouldStillFindItemByIdAfterItemAvailabilityChanges() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();
        Book book = new Book("B-1", "Effective Java", "Joshua Bloch", "978-0134685991");
        repository.save(book);

        // Act
        book.markBorrowed();
        Optional<LibraryItem> found = repository.findById("B-1");

        // Assert
        assertTrue(found.isPresent());
        assertFalse(found.get().isAvailable());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenSavingNullItem() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.save(null));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenFindingItemWithBlankId() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.findById("   "));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCheckingItemExistsWithNullId() {
        // Arrange
        ItemRepository repository = new InMemoryItemRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.existsById(null));
    }

    @Test
    void shouldSaveAndFindPatronByIdInPatronRepository() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();
        Patron student = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());

        // Act
        repository.save(student);
        Optional<Patron> found = repository.findById("P-1");

        // Assert
        assertEquals(Optional.of(student), found);
    }

    @Test
    void shouldReturnTrueWhenPatronExistsByIdAndFalseWhenUnknown() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();
        repository.save(new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy()));

        // Act & Assert
        assertTrue(repository.existsById("P-1"));
        assertFalse(repository.existsById("P-999"));
    }

    @Test
    void shouldOverwriteExistingEntryWhenSavingPatronWithSameId() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();
        Patron original = new Student("P-1", "Alice", "old@uni.edu", new LinearFineStrategy());
        Patron updated = new Student("P-1", "Alice", "new@uni.edu", new LinearFineStrategy());
        repository.save(original);

        // Act
        repository.save(updated);

        // Assert
        assertEquals(Optional.of(updated), repository.findById("P-1"));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void shouldReturnAllSavedPatronsInUnmodifiableInsertionOrderList() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();
        Patron student = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        Patron faculty = new Faculty("P-2", "Dr. Bob", "bob@uni.edu", new LinearFineStrategy());
        repository.save(student);
        repository.save(faculty);

        // Act
        List<Patron> allPatrons = repository.findAll();

        // Assert
        assertEquals(List.of(student, faculty), allPatrons);
        assertThrows(UnsupportedOperationException.class, () -> allPatrons.add(student));
    }

    @Test
    void shouldReturnEmptyOptionalWhenPatronIdIsNotFound() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();

        // Act
        Optional<Patron> missing = repository.findById("P-UNKNOWN");

        // Assert
        assertTrue(missing.isEmpty());
    }

    @Test
    void shouldStillFindPatronByIdAfterPatronFineBalanceChanges() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();
        Student student = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        repository.save(student);

        // Act
        student.assessFine(new BigDecimal("2.50"));
        Optional<Patron> found = repository.findById("P-1");

        // Assert
        assertTrue(found.isPresent());
        assertEquals(new BigDecimal("2.50"), found.get().getFineBalance());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenSavingNullPatron() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.save(null));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenFindingPatronWithBlankId() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.findById(" "));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCheckingPatronExistsWithBlankId() {
        // Arrange
        PatronRepository repository = new InMemoryPatronRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.existsById(""));
    }

    @Test
    void shouldSaveAndFindLoanByIdInLoanRepository() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();
        Patron student = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        LibraryItem book = new Book("B-1", "Effective Java", "Joshua Bloch", "978-0134685991");
        Loan loan = new Loan("L-1", student, book, BORROW_DATE);

        // Act
        repository.save(loan);
        Optional<Loan> found = repository.findById("L-1");

        // Assert
        assertEquals(Optional.of(loan), found);
    }

    @Test
    void shouldOverwriteExistingEntryWhenSavingLoanWithSameId() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();
        Patron student = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        Loan original = new Loan("L-1", student, new Book("B-1", "Book 1", "Author", "ISBN-1"), BORROW_DATE);
        Loan replacement = new Loan("L-1", student, new Book("B-2", "Book 2", "Author", "ISBN-2"), BORROW_DATE);
        repository.save(original);

        // Act
        repository.save(replacement);

        // Assert
        assertEquals(Optional.of(replacement), repository.findById("L-1"));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void shouldReturnAllSavedLoansInUnmodifiableInsertionOrderList() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();
        Patron student = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        Loan first = new Loan("L-1", student, new Book("B-1", "Book 1", "Author", "ISBN-1"), BORROW_DATE);
        Loan second = new Loan("L-2", student, new Dvd("D-1", "Inception", "Nolan", 148), BORROW_DATE);
        repository.save(first);
        repository.save(second);

        // Act
        List<Loan> allLoans = repository.findAll();

        // Assert
        assertEquals(List.of(first, second), allLoans);
        assertThrows(UnsupportedOperationException.class, () -> allLoans.add(first));
    }

    @Test
    void shouldReturnEmptyOptionalWhenLoanIdIsNotFound() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();

        // Act
        Optional<Loan> missing = repository.findById("L-999");

        // Assert
        assertTrue(missing.isEmpty());
    }

    @Test
    void shouldFindActiveAndReturnedLoansForMatchingPatronOnly() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();
        Patron alice = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        Patron bob = new Faculty("P-2", "Dr. Bob", "bob@uni.edu", new LinearFineStrategy());

        Loan aliceActiveLoan = new Loan("L-1", alice, new Book("B-1", "Book 1", "Author", "ISBN-1"), BORROW_DATE);
        Loan aliceReturnedLoan = new Loan("L-2", alice, new Magazine("M-1", "Java Mag", 10, "Oracle"), BORROW_DATE);
        aliceReturnedLoan.markReturned(BORROW_DATE.plusDays(2));
        Loan bobLoan = new Loan("L-3", bob, new Dvd("D-1", "Inception", "Nolan", 148), BORROW_DATE);

        repository.save(aliceActiveLoan);
        repository.save(aliceReturnedLoan);
        repository.save(bobLoan);

        // Act
        List<Loan> aliceLoans = repository.findByPatronId("  P-1  ");

        // Assert
        assertEquals(List.of(aliceActiveLoan, aliceReturnedLoan), aliceLoans);
        assertThrows(UnsupportedOperationException.class, () -> aliceLoans.add(bobLoan));
    }

    @Test
    void shouldReturnEmptyUnmodifiableListWhenPatronHasNoLoans() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();
        Patron alice = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        Loan aliceLoan = new Loan("L-1", alice, new Book("B-1", "Book 1", "Author", "ISBN-1"), BORROW_DATE);
        repository.save(aliceLoan);

        // Act
        List<Loan> loansForUnknown = repository.findByPatronId("P-999");

        // Assert
        assertTrue(loansForUnknown.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> loansForUnknown.add(aliceLoan));
    }

    @Test
    void shouldStillFindLoanByIdAfterLoanIsMarkedReturned() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();
        Patron student = new Student("P-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        Loan loan = new Loan("L-1", student, new Book("B-1", "Book 1", "Author", "ISBN-1"), BORROW_DATE);
        repository.save(loan);

        // Act
        loan.markReturned(BORROW_DATE.plusDays(5));
        Optional<Loan> found = repository.findById("L-1");

        // Assert
        assertTrue(found.isPresent());
        assertTrue(found.get().isReturned());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenSavingNullLoan() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.save(null));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenFindingLoanWithBlankId() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.findById("   "));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenFindingLoansByBlankPatronId() {
        // Arrange
        LoanRepository repository = new InMemoryLoanRepository();

        // Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> repository.findByPatronId(" "));
    }
}
