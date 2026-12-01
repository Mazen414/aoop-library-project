package com.library.repository;

import com.library.model.loan.Loan;

import java.util.List;
import java.util.Optional;

/**
 * Segregated persistence contract for {@link Loan} records.
 */
public interface LoanRepository {

    void save(Loan loan);

    Optional<Loan> findById(String id);

    List<Loan> findByPatronId(String patronId);

    List<Loan> findAll();
}
