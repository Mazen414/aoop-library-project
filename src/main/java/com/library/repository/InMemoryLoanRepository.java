package com.library.repository;

import com.library.model.loan.Loan;
import com.library.util.Validation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory {@link LoanRepository} backed by a {@link LinkedHashMap} keyed by immutable loan ID
 * so returning a loan never breaks map lookup integrity.
 */
public final class InMemoryLoanRepository implements LoanRepository {

    private final Map<String, Loan> loans;

    public InMemoryLoanRepository() {
        this.loans = new LinkedHashMap<>();
    }

    @Override
    public void save(Loan loan) {
        Validation.requireNonNull(loan, "loan");
        loans.put(loan.getLoanId(), loan);
    }

    @Override
    public Optional<Loan> findById(String id) {
        String validId = Validation.requireNonBlank(id, "id");
        return Optional.ofNullable(loans.get(validId));
    }

    @Override
    public List<Loan> findByPatronId(String patronId) {
        String validPatronId = Validation.requireNonBlank(patronId, "patronId");
        return loans.values().stream()
                .filter(loan -> loan.getPatron().getId().equals(validPatronId))
                .toList();
    }

    @Override
    public List<Loan> findAll() {
        return List.copyOf(loans.values());
    }
}
