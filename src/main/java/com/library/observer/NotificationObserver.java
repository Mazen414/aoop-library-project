package com.library.observer;

import com.library.util.Validation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * In-memory {@link LibraryObserver} that translates published {@link LibraryEvent} instances
 * into structured {@link Notification} records per patron without console output.
 */
public final class NotificationObserver implements LibraryObserver {

    private final List<Notification> notifications;

    public NotificationObserver() {
        this.notifications = new ArrayList<>();
    }

    @Override
    public void onEvent(LibraryEvent event) {
        Validation.requireNonNull(event, "event");
        String formattedMessage = formatMessage(event);
        notifications.add(new Notification(
                event.patronId(),
                event.eventType(),
                formattedMessage,
                event.occurredOn()
        ));
    }

    /**
     * Returns an unmodifiable snapshot of all generated notifications in arrival order.
     */
    public List<Notification> getNotifications() {
        return List.copyOf(notifications);
    }

    /**
     * Returns an unmodifiable list of all notifications addressed to {@code patronId}
     * using a side-effect-free Java Stream.
     */
    public List<Notification> getNotificationsForPatron(String patronId) {
        String validPatronId = Validation.requireNonBlank(patronId, "patronId");
        return notifications.stream()
                .filter(notification -> notification.patronId().equals(validPatronId))
                .toList();
    }

    private String formatMessage(LibraryEvent event) {
        StringBuilder message = new StringBuilder();
        message.append("[")
                .append(event.eventType().getLabel())
                .append("] ")
                .append(event.details());
        if (event.itemId() != null) {
            message.append(" | Item: ").append(event.itemId());
        }
        if (event.amount() != null) {
            message.append(" | Amount: $").append(event.amount());
        }
        return message.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        NotificationObserver that = (NotificationObserver) o;
        return Objects.equals(notifications, that.notifications);
    }

    @Override
    public int hashCode() {
        return Objects.hash(notifications);
    }

    @Override
    public String toString() {
        return "NotificationObserver{notifications=" + notifications + "}";
    }
}
