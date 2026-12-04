package com.library.service;

import com.library.exception.BorrowingLimitExceededException;
import com.library.exception.DuplicateItemException;
import com.library.exception.DuplicatePatronException;
import com.library.exception.InvalidFinePaymentException;
import com.library.exception.ItemNotAvailableException;
import com.library.exception.ItemNotFoundException;
import com.library.exception.LoanNotFoundException;
import com.library.exception.PatronNotFoundException;
import com.library.factory.IdGenerator;
import com.library.model.item.LibraryItem;
import com.library.model.loan.Loan;
import com.library.model.patron.FinePayment;
import com.library.model.patron.Patron;
import com.library.observer.EventType;
import com.library.observer.LibraryEvent;
import com.library.observer.LibraryObserver;
import com.library.repository.ItemRepository;
import com.library.repository.LoanRepository;
import com.library.repository.PatronRepository;
import com.library.util.Validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Core library domain coordinator implementing segregated catalog, patron, lending, and fine services.
 * Depends strictly on repository, ID generator, observer, and domain base abstractions (DIP).
 */
public class Library implements CatalogService, PatronService, LendingService, FineService {

    private final ItemRepository itemRepository;
    private final PatronRepository patronRepository;
    private final LoanRepository loanRepository;
    private final IdGenerator loanIdGenerator;
    private final IdGenerator paymentIdGenerator;
    private final List<LibraryObserver> observers;

    public Library(
            ItemRepository itemRepository,
            PatronRepository patronRepository,
            LoanRepository loanRepository,
            IdGenerator loanIdGenerator,
            IdGenerator paymentIdGenerator
    ) {
        this.itemRepository = Validation.requireNonNull(itemRepository, "itemRepository");
        this.patronRepository = Validation.requireNonNull(patronRepository, "patronRepository");
        this.loanRepository = Validation.requireNonNull(loanRepository, "loanRepository");
        this.loanIdGenerator = Validation.requireNonNull(loanIdGenerator, "loanIdGenerator");
        this.paymentIdGenerator = Validation.requireNonNull(paymentIdGenerator, "paymentIdGenerator");
        this.observers = new ArrayList<>();
    }

    public void addObserver(LibraryObserver observer) {
        Validation.requireNonNull(observer, "observer");
        boolean alreadyRegistered = observers.stream().anyMatch(existing -> existing == observer);
        if (!alreadyRegistered) {
            observers.add(observer);
        }
    }

    public void removeObserver(LibraryObserver observer) {
        Validation.requireNonNull(observer, "observer");
        observers.removeIf(existing -> existing == observer);
    }

    @Override
    public void addItem(LibraryItem item) {
        Validation.requireNonNull(item, "item");
        if (itemRepository.existsById(item.getId())) {
            throw new DuplicateItemException("Item already exists with ID: " + item.getId());
        }
        itemRepository.save(item);
    }

    @Override
    public LibraryItem findItemById(String itemId) {
        String validItemId = Validation.requireNonBlank(itemId, "itemId");
        return itemRepository.findById(validItemId)
                .orElseThrow(() -> new ItemNotFoundException("Item not found: " + validItemId));
    }

    @Override
    public List<LibraryItem> getAvailableItems() {
        return itemRepository.findAll().stream()
                .filter(LibraryItem::isAvailable)
                .toList();
    }

    @Override
    public List<LibraryItem> searchItemsByTitle(String keyword) {
        String normalizedKeyword = Validation.requireNonBlank(keyword, "keyword")
                .toLowerCase(Locale.ROOT);
        return itemRepository.findAll().stream()
                .filter(item -> item.getTitle().toLowerCase(Locale.ROOT).contains(normalizedKeyword))
                .toList();
    }

    @Override
    public void registerPatron(Patron patron) {
        Validation.requireNonNull(patron, "patron");
        if (patronRepository.existsById(patron.getId())) {
            throw new DuplicatePatronException("Patron already exists with ID: " + patron.getId());
        }
        patronRepository.save(patron);
    }

    @Override
    public Patron findPatronById(String patronId) {
        String validPatronId = Validation.requireNonBlank(patronId, "patronId");
        return patronRepository.findById(validPatronId)
                .orElseThrow(() -> new PatronNotFoundException("Patron not found: " + validPatronId));
    }

    @Override
    public List<Patron> getAllPatrons() {
        return List.copyOf(patronRepository.findAll());
    }

    @Override
    public Loan borrowItem(String patronId, String itemId, LocalDate borrowDate) {
        String validPatronId = Validation.requireNonBlank(patronId, "patronId");
        String validItemId = Validation.requireNonBlank(itemId, "itemId");
        Validation.requireNonNull(borrowDate, "borrowDate");

        Patron patron = findPatronById(validPatronId);
        LibraryItem item = findItemById(validItemId);

        if (!item.isAvailable()) {
            throw new ItemNotAvailableException("Item is currently unavailable for borrowing: " + validItemId);
        }

        long activeLoanCount = loanRepository.findByPatronId(patron.getId()).stream()
                .filter(Loan::isActive)
                .count();
        if (activeLoanCount >= patron.getBorrowingLimit()) {
            throw new BorrowingLimitExceededException(
                    "Patron " + patron.getId() + " has reached the borrowing limit of "
                            + patron.getBorrowingLimit() + " active loans."
            );
        }

        Loan loan = new Loan(loanIdGenerator.nextId(), patron, item, borrowDate);
        loanRepository.save(loan);

        notifyObservers(new LibraryEvent(
                EventType.ITEM_BORROWED,
                patron.getId(),
                item.getId(),
                borrowDate,
                null,
                "Borrowed '" + item.getTitle() + "' (Loan " + loan.getLoanId() + ", due " + loan.getDueDate() + ")"
        ));
        return loan;
    }

    @Override
    public BigDecimal returnItem(String loanId, LocalDate returnDate) {
        String validLoanId = Validation.requireNonBlank(loanId, "loanId");
        Validation.requireNonNull(returnDate, "returnDate");

        Loan loan = findLoanById(validLoanId);
        BigDecimal fine = loan.markReturned(returnDate);

        notifyObservers(new LibraryEvent(
                EventType.ITEM_RETURNED,
                loan.getPatron().getId(),
                loan.getItem().getId(),
                returnDate,
                fine,
                "Returned '" + loan.getItem().getTitle() + "' (Loan " + loan.getLoanId() + ")"
        ));

        if (fine.compareTo(BigDecimal.ZERO) > 0) {
            loan.getPatron().assessFine(fine);
            notifyObservers(new LibraryEvent(
                    EventType.FINE_ASSESSED,
                    loan.getPatron().getId(),
                    loan.getItem().getId(),
                    returnDate,
                    fine,
                    "Assessed overdue fine of $" + fine + " for loan " + loan.getLoanId()
            ));
        }

        return fine;
    }

    @Override
    public Loan findLoanById(String loanId) {
        String validLoanId = Validation.requireNonBlank(loanId, "loanId");
        return loanRepository.findById(validLoanId)
                .orElseThrow(() -> new LoanNotFoundException("Loan not found: " + validLoanId));
    }

    @Override
    public List<Loan> getActiveLoansForPatron(String patronId) {
        Patron patron = findPatronById(patronId);
        return loanRepository.findByPatronId(patron.getId()).stream()
                .filter(Loan::isActive)
                .toList();
    }

    @Override
    public List<LibraryItem> getBorrowedItemsByPatron(String patronId) {
        return getActiveLoansForPatron(patronId).stream()
                .map(Loan::getItem)
                .toList();
    }

    @Override
    public List<Loan> getOverdueLoans(LocalDate asOfDate) {
        Validation.requireNonNull(asOfDate, "asOfDate");
        return loanRepository.findAll().stream()
                .filter(Loan::isActive)
                .filter(loan -> !asOfDate.isBefore(loan.getBorrowDate()))
                .filter(loan -> loan.isOverdue(asOfDate))
                .toList();
    }

    @Override
    public BigDecimal calculateOverdueFine(String loanId, LocalDate asOfDate) {
        String validLoanId = Validation.requireNonBlank(loanId, "loanId");
        Validation.requireNonNull(asOfDate, "asOfDate");
        Loan loan = findLoanById(validLoanId);
        return loan.calculateOverdueFine(asOfDate);
    }

    @Override
    public FinePayment payFine(String patronId, BigDecimal amount, LocalDate paymentDate) {
        String validPatronId = Validation.requireNonBlank(patronId, "patronId");
        Validation.requireNonNull(amount, "amount");
        Validation.requireNonNull(paymentDate, "paymentDate");

        Patron patron = findPatronById(validPatronId);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidFinePaymentException("Payment amount must be positive, but was: " + amount);
        }
        BigDecimal normalizedAmount = Validation.normalizeMoney(amount, "amount");
        if (normalizedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidFinePaymentException("Payment amount must be at least 0.01, but was: " + amount);
        }
        BigDecimal currentBalance = patron.getFineBalance();
        if (currentBalance.compareTo(BigDecimal.ZERO) == 0) {
            throw new InvalidFinePaymentException("Cannot process payment when no fine balance is owed.");
        }
        if (normalizedAmount.compareTo(currentBalance) > 0) {
            throw new InvalidFinePaymentException(
                    "Payment amount " + normalizedAmount + " exceeds current fine balance of " + currentBalance + "."
            );
        }

        FinePayment payment = patron.payFine(paymentIdGenerator.nextId(), normalizedAmount, paymentDate);
        notifyObservers(new LibraryEvent(
                EventType.FINE_PAID,
                patron.getId(),
                null,
                paymentDate,
                payment.amount(),
                "Fine payment " + payment.paymentId() + " recorded for patron " + patron.getId()
        ));
        return payment;
    }

    @Override
    public BigDecimal calculateTotalOutstandingFines() {
        BigDecimal total = patronRepository.findAll().stream()
                .map(Patron::getFineBalance)
                .reduce(Validation.ZERO_MONEY, BigDecimal::add);
        return Validation.normalizeMoney(total, "totalOutstandingFines");
    }

    @Override
    public BigDecimal calculateTotalAccruedOverdueFines(LocalDate asOfDate) {
        Validation.requireNonNull(asOfDate, "asOfDate");
        BigDecimal total = loanRepository.findAll().stream()
                .filter(Loan::isActive)
                .filter(loan -> !asOfDate.isBefore(loan.getBorrowDate()))
                .map(loan -> loan.calculateOverdueFine(asOfDate))
                .reduce(Validation.ZERO_MONEY, BigDecimal::add);
        return Validation.normalizeMoney(total, "totalAccruedOverdueFines");
    }

    private void notifyObservers(LibraryEvent event) {
        for (LibraryObserver observer : List.copyOf(observers)) {
            observer.onEvent(event);
        }
    }
}
