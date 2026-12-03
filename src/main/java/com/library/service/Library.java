package com.library.service;

import com.library.exception.BorrowingLimitExceededException;
import com.library.exception.DuplicateItemException;
import com.library.exception.DuplicatePatronException;
import com.library.exception.ItemNotAvailableException;
import com.library.exception.ItemNotFoundException;
import com.library.exception.LoanNotFoundException;
import com.library.exception.PatronNotFoundException;
import com.library.factory.IdGenerator;
import com.library.model.item.LibraryItem;
import com.library.model.loan.Loan;
import com.library.model.patron.Patron;
import com.library.repository.ItemRepository;
import com.library.repository.LoanRepository;
import com.library.repository.PatronRepository;
import com.library.util.Validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Core library domain coordinator implementing segregated catalog, patron, and lending services.
 * Depends strictly on repository, ID generator, and domain base abstractions (DIP).
 */
public class Library implements CatalogService, PatronService, LendingService {

    private final ItemRepository itemRepository;
    private final PatronRepository patronRepository;
    private final LoanRepository loanRepository;
    private final IdGenerator loanIdGenerator;

    public Library(
            ItemRepository itemRepository,
            PatronRepository patronRepository,
            LoanRepository loanRepository,
            IdGenerator loanIdGenerator
    ) {
        this.itemRepository = Validation.requireNonNull(itemRepository, "itemRepository");
        this.patronRepository = Validation.requireNonNull(patronRepository, "patronRepository");
        this.loanRepository = Validation.requireNonNull(loanRepository, "loanRepository");
        this.loanIdGenerator = Validation.requireNonNull(loanIdGenerator, "loanIdGenerator");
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
        return loan;
    }

    @Override
    public BigDecimal returnItem(String loanId, LocalDate returnDate) {
        String validLoanId = Validation.requireNonBlank(loanId, "loanId");
        Validation.requireNonNull(returnDate, "returnDate");

        Loan loan = findLoanById(validLoanId);
        BigDecimal fine = loan.markReturned(returnDate);
        if (fine.compareTo(BigDecimal.ZERO) > 0) {
            loan.getPatron().assessFine(fine);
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
}
