package com.library.observer;

/**
 * Functional observer interface notified whenever a {@link LibraryEvent} occurs.
 */
@FunctionalInterface
public interface LibraryObserver {

    /**
     * Handles a published domain event.
     *
     * @param event non-null library domain event
     */
    void onEvent(LibraryEvent event);
}
