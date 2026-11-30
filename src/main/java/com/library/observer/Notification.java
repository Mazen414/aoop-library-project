package com.library.observer;

import com.library.util.Validation;

import java.time.LocalDate;

/**
 * Immutable notification record addressed to a specific patron in response to a {@link LibraryEvent}.
 */
public record Notification(
        String patronId,
        EventType eventType,
        String message,
        LocalDate occurredOn
) {

    public Notification {
        patronId = Validation.requireNonBlank(patronId, "patronId");
        eventType = Validation.requireNonNull(eventType, "eventType");
        message = Validation.requireNonBlank(message, "message");
        occurredOn = Validation.requireNonNull(occurredOn, "occurredOn");
    }
}
