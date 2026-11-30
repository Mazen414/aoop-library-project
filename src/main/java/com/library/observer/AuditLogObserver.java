package com.library.observer;

import com.library.util.Validation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * In-memory {@link LibraryObserver} that records every published {@link LibraryEvent}
 * for deterministic auditing and Stream-based querying without console output.
 */
public final class AuditLogObserver implements LibraryObserver {

    private final List<LibraryEvent> events;

    public AuditLogObserver() {
        this.events = new ArrayList<>();
    }

    @Override
    public void onEvent(LibraryEvent event) {
        events.add(Validation.requireNonNull(event, "event"));
    }

    /**
     * Returns an unmodifiable snapshot of all captured events in arrival order.
     */
    public List<LibraryEvent> getEvents() {
        return List.copyOf(events);
    }

    /**
     * Returns an unmodifiable list of all captured events matching {@code type}
     * using a side-effect-free Java Stream.
     */
    public List<LibraryEvent> getEventsByType(EventType type) {
        Validation.requireNonNull(type, "type");
        return events.stream()
                .filter(event -> event.eventType() == type)
                .toList();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AuditLogObserver that = (AuditLogObserver) o;
        return Objects.equals(events, that.events);
    }

    @Override
    public int hashCode() {
        return Objects.hash(events);
    }

    @Override
    public String toString() {
        return "AuditLogObserver{events=" + events + "}";
    }
}
