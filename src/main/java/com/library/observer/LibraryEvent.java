package com.library.observer;

import com.library.util.Validation;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Immutable domain event published to registered {@link LibraryObserver} instances.
 * {@code itemId} may be {@code null} for patron-level events (such as {@link EventType#FINE_PAID}),
 * and {@code amount} may be {@code null} when no monetary value applies.
 */
public record LibraryEvent(
        EventType eventType,
        String patronId,
        String itemId,
        LocalDate occurredOn,
        BigDecimal amount,
        String details
) {

    public LibraryEvent {
        eventType = Validation.requireNonNull(eventType, "eventType");
        patronId = Validation.requireNonBlank(patronId, "patronId");
        if (itemId != null) {
            itemId = Validation.requireNonBlank(itemId, "itemId");
        }
        occurredOn = Validation.requireNonNull(occurredOn, "occurredOn");
        if (amount != null) {
            amount = Validation.requireNonNegativeMoney(amount, "amount");
        }
        details = Validation.requireNonBlank(details, "details");
    }
}
