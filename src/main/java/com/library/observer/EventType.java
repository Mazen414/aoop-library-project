package com.library.observer;

/**
 * Categorizes domain lifecycle events emitted by the library service.
 */
public enum EventType {

    ITEM_BORROWED("Item Borrowed"),
    ITEM_RETURNED("Item Returned"),
    FINE_ASSESSED("Fine Assessed"),
    FINE_PAID("Fine Paid");

    private final String label;

    EventType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
