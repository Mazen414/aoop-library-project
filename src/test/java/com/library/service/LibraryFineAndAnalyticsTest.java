package com.library.service;

import com.library.exception.InvalidFinePaymentException;
import com.library.exception.InvalidLibraryArgumentException;
import com.library.exception.InvalidLoanOperationException;
import com.library.exception.LoanNotFoundException;
import com.library.exception.PatronNotFoundException;
import com.library.factory.LibraryItemFactory;
import com.library.factory.PatronFactory;
import com.library.factory.SequentialIdGenerator;
import com.library.model.item.Book;
import com.library.model.item.Dvd;
import com.library.model.item.Magazine;
import com.library.model.loan.Loan;
import com.library.model.patron.Faculty;
import com.library.model.patron.FinePayment;
import com.library.model.patron.Student;
import com.library.observer.AuditLogObserver;
import com.library.observer.EventType;
import com.library.observer.LibraryEvent;
import com.library.observer.LibraryObserver;
import com.library.observer.Notification;
import com.library.observer.NotificationObserver;
import com.library.repository.InMemoryItemRepository;
import com.library.repository.InMemoryLoanRepository;
import com.library.repository.InMemoryPatronRepository;
import com.library.strategy.CappedFineDecorator;
import com.library.strategy.FineCalculationStrategy;
import com.library.strategy.GracePeriodFineDecorator;
import com.library.strategy.LinearFineStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryFineAndAnalyticsTest {

    private static final LocalDate BORROW_DATE = LocalDate.of(2026, 9, 1);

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
    void shouldReturnZeroFineWhenActiveLoanIsEvaluatedOnExactDueDate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(student);
        library.addItem(magazine);
        Loan loan = library.borrowItem(student.getId(), magazine.getId(), BORROW_DATE);

        // Act
        BigDecimal fine = library.calculateOverdueFine(loan.getLoanId(), BORROW_DATE.plusDays(3));

        // Assert
        assertEquals(new BigDecimal("0.00"), fine);
    }

    @Test
    void shouldCalculateStudentAndFacultyOverdueFinesOnActiveLoansOneDayLate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Faculty faculty = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        Magazine mag1 = itemFactory.createMagazine("Mag 1", 1, "Oracle");
        Magazine mag2 = itemFactory.createMagazine("Mag 2", 2, "Oracle");
        library.registerPatron(student);
        library.registerPatron(faculty);
        library.addItem(mag1);
        library.addItem(mag2);
        Loan studentLoan = library.borrowItem(student.getId(), mag1.getId(), BORROW_DATE);
        Loan facultyLoan = library.borrowItem(faculty.getId(), mag2.getId(), BORROW_DATE);
        LocalDate oneDayLate = BORROW_DATE.plusDays(4);

        // Act
        BigDecimal studentFine = library.calculateOverdueFine(studentLoan.getLoanId(), oneDayLate);
        BigDecimal facultyFine = library.calculateOverdueFine(facultyLoan.getLoanId(), oneDayLate);

        // Assert
        assertEquals(new BigDecimal("0.50"), studentFine);
        assertEquals(new BigDecimal("0.25"), facultyFine);
    }

    @Test
    void shouldKeepReturnedLoanOverdueFineFrozenWhenEvaluatedLater() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(student);
        library.addItem(magazine);
        Loan loan = library.borrowItem(student.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));

        // Act
        BigDecimal frozenFine = library.calculateOverdueFine(loan.getLoanId(), BORROW_DATE.plusDays(30));

        // Assert
        assertEquals(new BigDecimal("1.00"), frozenFine);
    }

    @Test
    void shouldThrowLoanNotFoundExceptionWhenCalculatingFineForUnknownLoan() {
        // Arrange & Act & Assert
        assertThrows(
                LoanNotFoundException.class,
                () -> library.calculateOverdueFine("LOAN-999", BORROW_DATE.plusDays(5))
        );
    }

    @Test
    void shouldThrowInvalidLoanOperationExceptionWhenCalculatingFineBeforeBorrowDate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);
        Loan loan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);

        // Act & Assert
        assertThrows(
                InvalidLoanOperationException.class,
                () -> library.calculateOverdueFine(loan.getLoanId(), BORROW_DATE.minusDays(1))
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCalculatingFineWithNullDate() {
        // Arrange
        Student student = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(student);
        library.addItem(book);
        Loan loan = library.borrowItem(student.getId(), book.getId(), BORROW_DATE);

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> library.calculateOverdueFine(loan.getLoanId(), null)
        );
    }

    @Test
    void shouldReturnZeroTotalOutstandingFinesWhenNoFinesAreOwed() {
        // Arrange
        library.registerPatron(patronFactory.createStudent("Alice", "alice@uni.edu"));

        // Act
        BigDecimal totalOutstanding = library.calculateTotalOutstandingFines();

        // Assert
        assertEquals(new BigDecimal("0.00"), totalOutstanding);
    }

    @Test
    void shouldSumOutstandingFinesAcrossMultiplePatronsAndReflectPayments() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Faculty bob = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        Magazine mag1 = itemFactory.createMagazine("Mag 1", 1, "Oracle");
        Magazine mag2 = itemFactory.createMagazine("Mag 2", 2, "Oracle");
        library.registerPatron(alice);
        library.registerPatron(bob);
        library.addItem(mag1);
        library.addItem(mag2);

        Loan aliceLoan = library.borrowItem(alice.getId(), mag1.getId(), BORROW_DATE);
        Loan bobLoan = library.borrowItem(bob.getId(), mag2.getId(), BORROW_DATE);
        library.returnItem(aliceLoan.getLoanId(), BORROW_DATE.plusDays(7));
        library.returnItem(bobLoan.getLoanId(), BORROW_DATE.plusDays(7));

        // Act
        BigDecimal totalBeforePayment = library.calculateTotalOutstandingFines();
        library.payFine(alice.getId(), new BigDecimal("1.50"), BORROW_DATE.plusDays(8));
        BigDecimal totalAfterPayment = library.calculateTotalOutstandingFines();

        // Assert
        assertEquals(new BigDecimal("3.00"), totalBeforePayment);
        assertEquals(new BigDecimal("1.50"), totalAfterPayment);
    }

    @Test
    void shouldReturnZeroTotalAccruedOverdueFinesWhenAllActiveLoansAreWithinDueDate() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(alice);
        library.addItem(book);
        library.borrowItem(alice.getId(), book.getId(), BORROW_DATE);

        // Act
        BigDecimal accrued = library.calculateTotalAccruedOverdueFines(BORROW_DATE.plusDays(14));

        // Assert
        assertEquals(new BigDecimal("0.00"), accrued);
    }

    @Test
    void shouldSumAccruedOverdueFinesAcrossActiveLoansWhileIgnoringReturnedAndFutureLoans() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Faculty bob = patronFactory.createFaculty("Dr. Bob", "bob@uni.edu");
        Magazine activeAliceMag = itemFactory.createMagazine("Mag 1", 1, "Oracle");
        Dvd activeBobDvd = itemFactory.createDvd("Inception", "Christopher Nolan", 148);
        Magazine returnedAliceMag = itemFactory.createMagazine("Mag 2", 2, "Oracle");
        Book futureBobBook = itemFactory.createBook("Future Book", "Author", "ISBN-99");

        library.registerPatron(alice);
        library.registerPatron(bob);
        library.addItem(activeAliceMag);
        library.addItem(activeBobDvd);
        library.addItem(returnedAliceMag);
        library.addItem(futureBobBook);

        library.borrowItem(alice.getId(), activeAliceMag.getId(), BORROW_DATE);
        library.borrowItem(bob.getId(), activeBobDvd.getId(), BORROW_DATE);
        Loan returnedLoan = library.borrowItem(alice.getId(), returnedAliceMag.getId(), BORROW_DATE);
        library.returnItem(returnedLoan.getLoanId(), BORROW_DATE.plusDays(5));
        library.borrowItem(bob.getId(), futureBobBook.getId(), BORROW_DATE.plusDays(20));

        // Act (10 days after borrow: Alice mag is 7d late = $3.50; Bob dvd is 3d late = $0.75)
        BigDecimal totalAccrued = library.calculateTotalAccruedOverdueFines(BORROW_DATE.plusDays(10));

        // Assert
        assertEquals(new BigDecimal("4.25"), totalAccrued);
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenAccruedFinesDateIsNull() {
        // Arrange & Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> library.calculateTotalAccruedOverdueFines(null)
        );
    }

    @Test
    void shouldProcessPartialFinePaymentAndGenerateSequentialPaymentId() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(7));
        LocalDate paymentDate = BORROW_DATE.plusDays(8);

        // Act
        FinePayment payment = library.payFine(alice.getId(), new BigDecimal("0.75"), paymentDate);

        // Assert
        assertEquals(new FinePayment("PAY-1", new BigDecimal("0.75"), paymentDate), payment);
        assertEquals(new BigDecimal("1.25"), alice.getFineBalance());
    }

    @Test
    void shouldClearPatronBalanceWhenPayingExactBalanceBoundary() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));

        // Act
        FinePayment payment = library.payFine(alice.getId(), new BigDecimal("1.00"), BORROW_DATE.plusDays(6));

        // Assert
        assertEquals(new BigDecimal("1.00"), payment.amount());
        assertEquals(new BigDecimal("0.00"), alice.getFineBalance());
    }

    @Test
    void shouldNotConsumePaymentIdWhenFinePaymentFailsPreconditionChecks() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));
        LocalDate paymentDate = BORROW_DATE.plusDays(6);

        assertThrows(InvalidFinePaymentException.class, () -> library.payFine(alice.getId(), BigDecimal.ZERO, paymentDate));
        assertThrows(InvalidFinePaymentException.class, () -> library.payFine(alice.getId(), new BigDecimal("1.01"), paymentDate));
        assertThrows(PatronNotFoundException.class, () -> library.payFine("PAT-999", new BigDecimal("0.50"), paymentDate));

        // Act
        FinePayment validPayment = library.payFine(alice.getId(), new BigDecimal("1.00"), paymentDate);

        // Assert
        assertEquals("PAY-1", validPayment.paymentId());
    }

    @Test
    void shouldThrowInvalidFinePaymentExceptionWhenPayingZeroAmountBoundary() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));

        // Act & Assert
        assertThrows(
                InvalidFinePaymentException.class,
                () -> library.payFine(alice.getId(), new BigDecimal("0.00"), BORROW_DATE.plusDays(6))
        );
    }

    @Test
    void shouldThrowInvalidFinePaymentExceptionWhenPayingNegativeAmount() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));

        // Act & Assert
        assertThrows(
                InvalidFinePaymentException.class,
                () -> library.payFine(alice.getId(), new BigDecimal("-0.50"), BORROW_DATE.plusDays(6))
        );
    }

    @Test
    void shouldThrowInvalidFinePaymentExceptionWhenPatronHasZeroFineBalance() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        library.registerPatron(alice);

        // Act & Assert
        assertThrows(
                InvalidFinePaymentException.class,
                () -> library.payFine(alice.getId(), new BigDecimal("0.50"), BORROW_DATE)
        );
    }

    @Test
    void shouldThrowInvalidFinePaymentExceptionWhenPaymentExceedsBalanceByOneCent() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));

        // Act & Assert
        assertThrows(
                InvalidFinePaymentException.class,
                () -> library.payFine(alice.getId(), new BigDecimal("1.01"), BORROW_DATE.plusDays(6))
        );
    }

    @Test
    void shouldThrowPatronNotFoundExceptionWhenPayingFineForUnknownPatron() {
        // Arrange & Act & Assert
        assertThrows(
                PatronNotFoundException.class,
                () -> library.payFine("PAT-999", new BigDecimal("1.00"), BORROW_DATE)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenPayFineReceivesNullAmountOrNullDate() {
        // Arrange
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        library.registerPatron(alice);

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> library.payFine(alice.getId(), null, BORROW_DATE)
        );
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> library.payFine(alice.getId(), new BigDecimal("1.00"), null)
        );
    }

    @Test
    void shouldApplyPatronDecoratedFineStrategyInsideLibraryForActiveAndReturnedLoans() {
        // Arrange
        FineCalculationStrategy decoratedStrategy = new CappedFineDecorator(
                new GracePeriodFineDecorator(new LinearFineStrategy(), 2L),
                new BigDecimal("2.00")
        );
        PatronFactory customPatronFactory = new PatronFactory(new SequentialIdGenerator("CUSTOM"), decoratedStrategy);
        Student student = customPatronFactory.createStudent("Grace", "grace@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(student);
        library.addItem(magazine);
        Loan loan = library.borrowItem(student.getId(), magazine.getId(), BORROW_DATE);

        // Act (due day 3: day 5 is 2d late = within grace; day 20 is 17d late -> capped at $2.00)
        BigDecimal withinGrace = library.calculateOverdueFine(loan.getLoanId(), BORROW_DATE.plusDays(5));
        BigDecimal cappedOnReturn = library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(20));

        // Assert
        assertEquals(new BigDecimal("0.00"), withinGrace);
        assertEquals(new BigDecimal("2.00"), cappedOnReturn);
        assertEquals(new BigDecimal("2.00"), student.getFineBalance());
    }

    @Test
    void shouldNotifyAuditLogAndNotificationObserversAcrossFullLateReturnAndPaymentLifecycle() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();
        NotificationObserver notificationObserver = new NotificationObserver();
        library.addObserver(auditLog);
        library.addObserver(notificationObserver);

        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);

        // Act
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(5));
        library.payFine(alice.getId(), new BigDecimal("1.00"), BORROW_DATE.plusDays(6));

        // Assert
        List<EventType> recordedTypes = auditLog.getEvents().stream()
                .map(LibraryEvent::eventType)
                .toList();
        assertEquals(
                List.of(EventType.ITEM_BORROWED, EventType.ITEM_RETURNED, EventType.FINE_ASSESSED, EventType.FINE_PAID),
                recordedTypes
        );
        List<Notification> aliceNotifications = notificationObserver.getNotificationsForPatron(alice.getId());
        assertEquals(4, aliceNotifications.size());
        assertEquals(EventType.FINE_PAID, aliceNotifications.get(3).eventType());
        assertTrue(aliceNotifications.get(3).message().contains("$1.00"));
    }

    @Test
    void shouldNotAssessFineOrPublishFineAssessedEventWhenReturnedOnExactDueDate() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();
        library.addObserver(auditLog);
        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);

        // Act
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(3));

        // Assert
        assertTrue(auditLog.getEventsByType(EventType.FINE_ASSESSED).isEmpty());
        assertEquals(1, auditLog.getEventsByType(EventType.ITEM_RETURNED).size());
        assertEquals(new BigDecimal("0.00"), auditLog.getEventsByType(EventType.ITEM_RETURNED).get(0).amount());
    }

    @Test
    void shouldNotifyLambdaLibraryObserverWhenLoanAndPaymentEventsOccur() {
        // Arrange
        List<LibraryEvent> captured = new ArrayList<>();
        LibraryObserver lambdaObserver = captured::add;
        library.addObserver(lambdaObserver);

        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Magazine magazine = itemFactory.createMagazine("Java Magazine", 1, "Oracle");
        library.registerPatron(alice);
        library.addItem(magazine);

        // Act
        Loan loan = library.borrowItem(alice.getId(), magazine.getId(), BORROW_DATE);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(4));
        library.payFine(alice.getId(), new BigDecimal("0.50"), BORROW_DATE.plusDays(5));

        // Assert
        assertEquals(4, captured.size());
        assertEquals(EventType.FINE_PAID, captured.get(3).eventType());
    }

    @Test
    void shouldNotDoubleNotifyWhenSameObserverIsAddedTwice() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();
        library.addObserver(auditLog);
        library.addObserver(auditLog);

        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(alice);
        library.addItem(book);

        // Act
        library.borrowItem(alice.getId(), book.getId(), BORROW_DATE);

        // Assert
        assertEquals(1, auditLog.getEvents().size());
    }

    @Test
    void shouldStopNotifyingObserverAfterRemoveObserverIsCalledEvenAfterPriorEvents() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();
        library.addObserver(auditLog);

        Student alice = patronFactory.createStudent("Alice", "alice@uni.edu");
        Book book = itemFactory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");
        library.registerPatron(alice);
        library.addItem(book);

        Loan loan = library.borrowItem(alice.getId(), book.getId(), BORROW_DATE);

        // Act
        library.removeObserver(auditLog);
        library.returnItem(loan.getLoanId(), BORROW_DATE.plusDays(16));

        // Assert
        assertEquals(1, auditLog.getEvents().size());
        assertEquals(EventType.ITEM_BORROWED, auditLog.getEvents().get(0).eventType());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenAddingOrRemovingNullObserver() {
        // Arrange & Act & Assert
        assertThrows(InvalidLibraryArgumentException.class, () -> library.addObserver(null));
        assertThrows(InvalidLibraryArgumentException.class, () -> library.removeObserver(null));
    }
}
