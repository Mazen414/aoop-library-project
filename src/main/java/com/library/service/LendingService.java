package com.library.service;

import com.library.model.item.LibraryItem;
import com.library.model.loan.Loan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Segregated service contract for borrowing, returning, and querying library loans.
 */
public interface LendingService {

    Loan borrowItem(String patronId, String itemId, LocalDate borrowDate);

    BigDecimal returnItem(String loanId, LocalDate returnDate);

    Loan findLoanById(String loanId);

    List<Loan> getActiveLoansForPatron(String patronId);

    List<LibraryItem> getBorrowedItemsByPatron(String patronId);

    List<Loan> getOverdueLoans(LocalDate asOfDate);
}
