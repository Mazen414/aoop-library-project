package com.library.service;

import com.library.exception.BorrowingLimitExceededException;
import com.library.exception.DuplicateItemException;
import com.library.exception.DuplicatePatronException;
import com.library.exception.InvalidLibraryArgumentException;
import com.library.exception.InvalidLoanOperationException;
import com.library.exception.ItemNotAvailableException;
import com.library.exception.ItemNotFoundException;
import com.library.exception.LoanNotFoundException;
import com.library.exception.PatronNotFoundException;
import com.library.factory.LibraryItemFactory;
import com.library.factory.PatronFactory;
import com.library.factory.SequentialIdGenerator;
import com.library.model.item.Book;
import com.library.model.item.Dvd;
import com.library.model.item.LibraryItem;
import com.library.model.item.Magazine;
import com.library.model.loan.Loan;
import com.library.model.patron.Faculty;
import com.library.model.patron.Patron;
import com.library.model.patron.Student;
import com.library.repository.InMemoryItemRepository;
import com.library.repository.InMemoryLoanRepository;
import com.library.repository.InMemoryPatronRepository;
import com.library.strategy.LinearFineStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryLendingTest {

    private static final LocalDate BORROW_DATE = LocalDate.of(2026, 8, 1);

    private Library library;
    private LibraryItemFactory itemFactory;
    private PatronFactory patronFactory;

    @BeforeEach
    void setUp() {
        library = new Library(
                new InMemoryItemRepository(),
                new InMemoryPatronRepository(),
                new InMemoryLoanRepository(),
                new SequentialIdGenerator("LOAN"),
                new SequentialIdGenerator("PAY")
        );
        itemFactory = new LibraryItemFactory(new SequentialIdGenerator("ITEM"));
        patronFactory = new PatronFactory(new SequentialIdGenerator("PAT"), new LinearFineStrategy());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenConstructedWithNullItemRepository() {
        // Arrange & Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Library(
                        null,
                        new InMemoryPatronRepository(),
                        new InMemoryLoanRepository(),
                        new SequentialIdGenerator("LOAN"),
                        new SequentialIdGenerator("PAY")
                )
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenConstructedWithNullPatronRepository() {
        // Arrange & Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Library(
                        new InMemoryItemRepository(),
                        null,
                        new InMemoryLoanRepository(),
                        new SequentialIdGenerator("LOAN"),
                        new SequentialIdGenerator("PAY")
                )
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenConstructedWithNullLoanRepository() {
        // Arrange & Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Library(
                        new InMemoryItemRepository(),
                        new InMemoryPatronRepository(),
                        null,
                        new SequentialIdGenerator("LOAN"),
                        new SequentialIdGenerator("PAY")
                )
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenConstructedWithNullLoanIdGenerator() {
        // Arrange & Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Library(
                        new InMemoryItemRepository(),
                        new InMemoryPatronRepository(),
                        new InMemoryLoanRepository(),
                        null,
                        new SequentialIdGenerator("PAY")
                )
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenConstructedWithNullPaymentIdGenerator() {
        // Arrange & Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Library(
                        new InMemoryItemRepository(),
                        new InMemoryPatronRepository(),
                        new InMemoryLoanRepository(),
                        new SequentialIdGenerator("LOAN"),
                        null
                )
        );
    }

    @Test
    void shouldAddAndFindItemByIdInCatalog() {
        // Arrange
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");

        // Act
        library.addItem(book);
        LibraryItem found = library.findItemById(book.getId());

        // Assert
        assertEquals(book, found);
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenAddingNullItem() {
        // Arrange & Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> library.addItem(null));
    }

    @Test
    void shouldThrowDuplicateItemExceptionWhenAddingItemWithExistingId() {
        // Arrange
        Book first = new Book("ITEM-1", "Effective Java", "Joshua Bloch", "978-0134685991");
        Book duplicate = new Book("ITEM-1", "Clean Code", "Robert Martin", "978-0132350884");
        library.addItem(first);

        // Act & Assert
        assertThrows(DuplicateItemException.class, () -> library.addItem(duplicate));
    }

    @Test
    void shouldThrowItemNotFoundExceptionWhenFindingUnknownItemId() {
        // Arrange & Act & Assert
        assertThrows(ItemNotFoundException.class, () -> library.findItemById("ITEM-999"));
    }

    @Test
    void shouldReturnOnlyAvailableItemsUsingStreamWhenSomeItemsAreBorrowed() {
        // Arrange
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        Dvd dvd = itemFactory.createDvd("Inception", "Christopher Nolan", 148);
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        library.addItem(book);
        library.addItem(dvd);
        library.registerPatron(student);
        library.borrowItem(student.getId(), book.getId(), BORROW_DATE);

        // Act
        List<LibraryItem> availableItems = library.getAvailableItems();

        // Assert
        assertEquals(List.of(dvd), availableItems);
    }

    @Test
    void shouldSearchItemsByTitleCaseInsensitively() {
        // Arrange
        Book effectiveJava = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        Magazine javaMag = itemFactory.createMagazine("JAVA Magazine", 42, "Oracle Press");
        Dvd inception = itemFactory.createDvd("Inception", "Christopher Nolan", 148);
        library.addItem(effectiveJava);
        library.addItem(javaMag);
        library.addItem(inception);

        // Act
        List<LibraryItem> matches = library.searchItemsByTitle("  jAvA  ");

        // Assert
        assertEquals(List.of(effectiveJava, javaMag), matches);
    }

    @Test
    void shouldReturnEmptyListWhenTitleSearchHasNoMatches() {
        // Arrange
        library.addItem(itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991"));

        // Act
        List<LibraryItem> matches = library.searchItemsByTitle("Rust");

        // Assert
        assertTrue(matches.isEmpty());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenTitleSearchKeywordIsBlank() {
        // Arrange & Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> library.searchItemsByTitle("   "));
    }

    @Test
    void shouldRegisterAndFindPatronById() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");

        // Act
        library.registerPatron(student);
        Patron found = library.findPatronById(student.getId());

        // Assert
        assertEquals(student, found);
    }

    @Test
    void shouldReturnAllRegisteredPatronsInUnmodifiableList() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Faculty faculty = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        library.registerPatron(student);
        library.registerPatron(faculty);

        // Act
        List<Patron> allPatrons = library.getAllPatrons();

        // Assert
        assertEquals(List.of(student, faculty), allPatrons);
        assertThrows(UnsupportedOperationException.class, () -> allPatrons.add(student));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenRegisteringNullPatron() {
        // Arrange & Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> library.registerPatron(null));
    }

    @Test
    void shouldThrowDuplicatePatronExceptionWhenRegisteringPatronWithExistingId() {
        // Arrange
        Student first = new Student("PAT-1", "Alice", "alice@uni.edu", new LinearFineStrategy());
        Faculty duplicate = new Faculty("PAT-1", "Dr. Bob", "bob@uni.edu", new LinearFineStrategy());
        library.registerPatron(first);

        // Act & Assert
        assertThrows(DuplicatePatronException.class, () -> library.registerPatron(duplicate));
    }

    @Test
    void shouldThrowPatronNotFoundExceptionWhenFindingUnknownPatronId() {
        // Arrange & Act & Assert
        assertThrows(PatronNotFoundException.class, () -> library.findPatronById("PAT-999"));
    }

    @Test
    void shouldBorrowItemGenerateSequentialLoanIdAndDerivePolymorphicDueDate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Dvd dvd = itemFactory.createDvd("Inception", "Christopher Nolan", 148);
        library.registerPatron(student);
        library.addItem(dvd);

        // Act
        Loan loan = library.borrowItem(student.getId(), dvd.getId(), BORROW_DATE);

        // Assert
        assertEquals("LOAN-1", loan.getLoanId());
        assertEquals(BORROW_DATE.plusDays(7), loan.getDueDate());
        assertFalse(dvd.isAvailable());
        assertEquals(loan, library.findLoanById("LOAN-1"));
    }

    @Test
    void shouldAllowStudentToBorrowExactlyThreeItemsUpToLimitBoundary() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        library.registerPatron(student);
        Book book1 = itemFactory.createBook("Book 1", "Author 1", "ISBN-1");
        Dvd dvd2 = itemFactory.createDvd("DVD 2", "Director 2", 120);
        Magazine mag3 = itemFactory.createMagazine("Mag 3", 1, "Publisher 3");
        library.addItem(book1);
        library.addItem(dvd2);
        library.addItem(mag3);

        // Act
        library.borrowItem(student.getId(), book1.getId(), BORROW_DATE);
        library.borrowItem(student.getId(), dvd2.getId(), BORROW_DATE);
        library.borrowItem(student.getId(), mag3.getId(), BORROW_DATE);

        // Assert
        assertEquals(3, library.getActiveLoansForPatron(student.getId()).size());
    }

    @Test
    void shouldThrowBorrowingLimitExceededExceptionWhenStudentAttemptsFourthActiveLoan() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        library.registerPatron(student);
        for (int i = 1; i <= 3; i++) {
            Book book = itemFactory.createBook("Book " + i, "Author", "ISBN-" + i);
            library.addItem(book);
            library.borrowItem(student.getId(), book.getId(), BORROW_DATE);
        }
        Book fourthBook = itemFactory.createBook("Book 4", "Author", "ISBN-4");
        library.addItem(fourthBook);

        // Act & Assert
        assertThrows(
                BorrowingLimitExceededException.class,
                () -> library.borrowItem(student.getId(), fourthBook.getId(), BORROW_DATE)
        );
        assertTrue(fourthBook.isAvailable());
    }

    @Test
    void shouldAllowFacultyToBorrowExactlyTenItemsUpToLimitBoundary() {
        // Arrange
        Faculty faculty = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        library.registerPatron(faculty);
        for (int i = 1; i <= 10; i++) {
            Book book = itemFactory.createBook("Book " + i, "Author", "ISBN-" + i);
            library.addItem(book);
            library.borrowItem(faculty.getId(), book.getId(), BORROW_DATE);
        }

        // Act
        List<Loan> activeLoans = library.getActiveLoansForPatron(faculty.getId());

        // Assert
        assertEquals(10, activeLoans.size());
    }

    @Test
    void shouldThrowBorrowingLimitExceededExceptionWhenFacultyAttemptsEleventhActiveLoan() {
        // Arrange
        Faculty faculty = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        library.registerPatron(faculty);
        for (int i = 1; i <= 10; i++) {
            Book book = itemFactory.createBook("Book " + i, "Author", "ISBN-" + i);
            library.addItem(book);
            library.borrowItem(faculty.getId(), book.getId(), BORROW_DATE);
        }
        Book eleventhBook = itemFactory.createBook("Book 11", "Author", "ISBN-11");
        library.addItem(eleventhBook);

        // Act & Assert
        assertThrows(
                BorrowingLimitExceededException.class,
                () -> library.borrowItem(faculty.getId(), eleventhBook.getId(), BORROW_DATE)
        );
        assertTrue(eleventhBook.isAvailable());
    }

    @Test
    void shouldFreeBorrowingSlotAndAllowNextBorrowAfterReturningOneItem() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        library.registerPatron(student);
        Book book1 = itemFactory.createBook("Book 1", "Author", "ISBN-1");
        Book book2 = itemFactory.createBook("Book 2", "Author", "ISBN-2");
        Book book3 = itemFactory.createBook("Book 3", "Author", "ISBN-3");
        Book book4 = itemFactory.createBook("Book 4", "Author", "ISBN-4");
        library.addItem(book1);
        library.addItem(book2);
        library.addItem(book3);
        library.addItem(book4);

        Loan firstLoan = library.borrowItem(student.getId(), book1.getId(), BORROW_DATE);
        library.borrowItem(student.getId(), book2.getId(), BORROW_DATE);
        library.borrowItem(student.getId(), book3.getId(), BORROW_DATE);

        // Act
        library.returnItem(firstLoan.getLoanId(), BORROW_DATE.plusDays(5));
        Loan fourthLoan = library.borrowItem(student.getId(), book4.getId(), BORROW_DATE.plusDays(5));

        // Assert
        assertEquals(3, library.getActiveLoansForPatron(student.getId()).size());
        assertEquals(book4, fourthLoan.getItem());
    }

    @Test
    void shouldAllowDifferentPatronToReBorrowItemAfterReturn() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Faculty bob = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(alice);
        library.registerPatron(bob);
        library.addItem(book);
        Loan aliceLoan = library.borrowItem(alice.getId(), book.getId(), BORROW_DATE);
        library.returnItem(aliceLoan.getLoanId(), BORROW_DATE.plusDays(3));

        // Act
        Loan bobLoan = library.borrowItem(bob.getId(), book.getId(), BORROW_DATE.plusDays(4));

        // Assert
        assertEquals(bob, bobLoan.getPatron());
        assertFalse(book.isAvailable());
    }

    @Test
    void shouldReturnZeroFineAndNotIncreaseBalanceWhenReturnedOnExactDueDate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);
        Loan loan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);

        // Act
        BigDecimal fine = library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(14));

        // Assert
        assertEquals(new BigDecimal("0.00"), fine);
        assertEquals(new BigDecimal("0.00"), student.getFineBalance());
        assertTrue(book.isAvailable());
    }

    @Test
    void shouldReturnAndAssessOverdueFineWhenReturnedOneDayAfterDueDate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 10, "Oracle");
        library.registerPatron(student);
        library.addItem(magazine);
        Loan loan = library.borrowItem(student.getId(), magazine.getId(), BORROW_DATE);

        // Act
        BigDecimal fine = library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(4));

        // Assert
        assertEquals(new BigDecimal("0.50"), fine);
        assertEquals(new BigDecimal("0.50"), student.getFineBalance());
    }

    @Test
    void shouldReturnActiveLoansAndBorrowedItemsForPatronExcludingReturnedLoans() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        Dvd dvd = itemFactory.createDvd("Inception", "Christopher Nolan", 148);
        library.registerPatron(student);
        library.addItem(book);
        library.addItem(dvd);
        Loan bookLoan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);
        Loan dvdLoan = library.borrowItem(student.getId(), dvd.getId(), BORROW_DATE);
        library.returnItem(bookLoan.getLoanId(), BORROW_DATE.plusDays(2));

        // Act
        List<Loan> activeLoans = library.getActiveLoansForPatron(student.getId());
        List<LibraryItem> borrowedItems = library.getBorrowedItemsByPatron(student.getId());

        // Assert
        assertEquals(List.of(dvdLoan), activeLoans);
        assertEquals(List.of(dvd), borrowedItems);
    }

    @Test
    void shouldNotConsumeLoanIdWhenBorrowingFailsPreconditionChecks() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);

        assertThrows(PatronNotFoundException.class, () -> library.borrowItem("PAT-999", book.getId(), BORROW_DATE));
        assertThrows(ItemNotFoundException.class, () -> library.borrowItem(student.getId(), "ITEM-999", BORROW_DATE));

        // Act
        Loan firstValidLoan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);
        assertThrows(ItemNotAvailableException.class, () -> library.borrowItem(student.getId(), book.getId(), BORROW_DATE));

        Book secondBook = itemFactory.createBook("Clean Code", "Robert Martin", "978-0132350884");
        library.addItem(secondBook);
        Loan secondValidLoan = library.borrowItem(student.getId(), secondBook.getId(), BORROW_DATE);

        // Assert
        assertEquals("LOAN-1", firstValidLoan.getLoanId());
        assertEquals("LOAN-2", secondValidLoan.getLoanId());
    }

    @Test
    void shouldReturnOverdueActiveLoansOnlyWhenPastDueDateAndIgnoreFutureBorrowDates() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        Book futureBook = itemFactory.createBook("Future Book", "Author", "ISBN-99");
        library.registerPatron(student);
        library.addItem(magazine);
        library.addItem(futureBook);

        Loan overdueMagazineLoan = library.borrowItem(student.getId(), magazine.getId(), BORROW_DATE);
        library.borrowItem(student.getId(), futureBook.getId(), BORROW_DATE.plusDays(10));

        // Act
        List<Loan> overdueLoans = library.getOverdueLoans(BORROW_DATE.plusDays(4));

        // Assert
        assertEquals(List.of(overdueMagazineLoan), overdueLoans);
    }

    @Test
    void shouldNotReportActiveLoanAsOverdueOnExactDueDateBoundary() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(student);
        library.addItem(magazine);
        library.borrowItem(student.getId(), magazine.getId(), BORROW_DATE);

        // Act
        List<Loan> overdueLoans = library.getOverdueLoans(BORROW_DATE.plusDays(3));

        // Assert
        assertTrue(overdueLoans.isEmpty());
    }

    @Test
    void shouldExcludeReturnedLateLoansFromOverdueLoansQuery() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(student);
        library.addItem(magazine);
        Loan loan = library.borrowItem(student.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));

        // Act
        List<Loan> overdueLoans = library.getOverdueLoans(BORROW_DATE.plusDays(10));

        // Assert
        assertTrue(overdueLoans.isEmpty());
    }

    @Test
    void shouldThrowPatronNotFoundExceptionWhenBorrowingForUnknownPatron() {
        // Arrange
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.addItem(book);

        // Act & Assert
        assertThrows(
                PatronNotFoundException.class,
                () -> library.borrowItem("PAT-999", book.getId(), BORROW_DATE)
        );
    }

    @Test
    void shouldThrowItemNotFoundExceptionWhenBorrowingUnknownItem() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        library.registerPatron(student);

        // Act & Assert
        assertThrows(
                ItemNotFoundException.class,
                () -> library.borrowItem(student.getId(), "ITEM-999", BORROW_DATE)
        );
    }

    @Test
    void shouldThrowItemNotAvailableExceptionWhenBorrowingAlreadyCheckedOutItem() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Faculty bob = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(alice);
        library.registerPatron(bob);
        library.addItem(book);
        library.borrowItem(alice.getId(), book.getId(), BORROW_DATE);

        // Act & Assert
        assertThrows(
                ItemNotAvailableException.class,
                () -> library.borrowItem(bob.getId(), book.getId(), BORROW_DATE)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenBorrowDateIsNull() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> library.borrowItem(student.getId(), book.getId(), null)
        );
    }

    @Test
    void shouldThrowLoanNotFoundExceptionWhenFindingUnknownLoanId() {
        // Arrange & Act & Assert
        assertThrows(LoanNotFoundException.class, () -> library.findLoanById("LOAN-999"));
    }

    @Test
    void shouldThrowLoanNotFoundExceptionWhenReturningUnknownLoanId() {
        // Arrange & Act & Assert
        assertThrows(
                LoanNotFoundException.class,
                () -> library.returnItem("LOAN-999", BORROW_DATE.plusDays(1))
        );
    }

    @Test
    void shouldThrowInvalidLoanOperationExceptionWhenReturningAlreadyReturnedLoan() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);
        Loan loan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(2));

        // Act & Assert
        assertThrows(
                InvalidLoanOperationException.class,
                () -> library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(3))
        );
    }

    @Test
    void shouldThrowInvalidLoanOperationExceptionWhenReturnDateIsBeforeBorrowDate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);
        Loan loan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);

        // Act & Assert
        assertThrows(
                InvalidLoanOperationException.class,
                () -> library.returnItem(loan.getLoanId(), BORROW_DATE.minusDays(1))
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenReturnDateIsNull() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);
        Loan loan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> library.returnItem(loan.getLoanId(), null)
        );
    }

    @Test
    void shouldThrowPatronNotFoundExceptionWhenQueryingActiveLoansForUnknownPatron() {
        // Arrange & Act & Assert
        assertThrows(
                PatronNotFoundException.class,
                () -> library.getActiveLoansForPatron("PAT-999")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenOverdueLoansDateIsNull() {
        // Arrange & Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> library.getOverdueLoans(null)
        );
    }
}
