package com.library.service;

import com.library.model.patron.FinePayment;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Segregated service contract for overdue fine calculation, fine payment processing,
 * and Stream-based financial analytics.
 */
public interface FineService {

    BigDecimal calculateOverdueFine(String loanId, LocalDate asOfDate);

    FinePayment payFine(String patronId, BigDecimal amount, LocalDate paymentDate);

    BigDecimal calculateTotalOutstandingFines();

    BigDecimal calculateTotalAccruedOverdueFines(LocalDate asOfDate);
}
