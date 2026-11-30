package com.library.observer;

import com.library.exception.InvalidLibraryArgumentException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryObserverTest {

    private static final LocalDate EVENT_DATE = LocalDate.of(2026, 6, 1);

    @Test
    void shouldNormalizeMoneyAndTrimFieldsWhenConstructingLibraryEvent() {
        // Arrange & Act
        LibraryEvent event = new LibraryEvent(
                EventType.FINE_ASSESSED,
                "  PAT-1  ",
                "  ITEM-1  ",
                EVENT_DATE,
                new BigDecimal("1.5"),
                "  Overdue fine assessed  "
        );

        // Assert
        assertEquals("PAT-1", event.patronId());
        assertEquals("ITEM-1", event.itemId());
        assertEquals(new BigDecimal("1.50"), event.amount());
        assertEquals("Overdue fine assessed", event.details());
    }

    @Test
    void shouldAllowNullItemIdAndNullAmountWhenApplicableForLibraryEvent() {
        // Arrange & Act
        LibraryEvent borrowEvent = new LibraryEvent(
                EventType.ITEM_BORROWED,
                "PAT-1",
                "ITEM-1",
                EVENT_DATE,
                null,
                "Borrowed book"
        );
        LibraryEvent paymentEvent = new LibraryEvent(
                EventType.FINE_PAID,
                "PAT-1",
                null,
                EVENT_DATE,
                new BigDecimal("2.00"),
                "Paid fine"
        );

        // Assert
        assertNull(borrowEvent.amount());
        assertNull(paymentEvent.itemId());
    }

    @Test
    void shouldConsiderTwoLibraryEventsEqualByValueEvenWhenInputAmountScalesDiffer() {
        // Arrange
        LibraryEvent first = new LibraryEvent(
                EventType.FINE_PAID,
                "PAT-1",
                null,
                EVENT_DATE,
                new BigDecimal("2.5"),
                "Paid fine"
        );
        LibraryEvent second = new LibraryEvent(
                EventType.FINE_PAID,
                "PAT-1",
                null,
                EVENT_DATE,
                new BigDecimal("2.50"),
                "Paid fine"
        );

        // Act & Assert
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenLibraryEventTypeIsNull() {
        // Arrange
        EventType nullType = null;

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new LibraryEvent(nullType, "PAT-1", "ITEM-1", EVENT_DATE, null, "Details")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenLibraryEventPatronIdIsBlank() {
        // Arrange
        String blankPatronId = "   ";

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new LibraryEvent(EventType.ITEM_BORROWED, blankPatronId, "ITEM-1", EVENT_DATE, null, "Details")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenNonNullLibraryEventItemIdIsBlank() {
        // Arrange
        String blankItemId = "  ";

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", blankItemId, EVENT_DATE, null, "Details")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenLibraryEventOccurredOnIsNull() {
        // Arrange
        LocalDate nullDate = null;

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "ITEM-1", nullDate, null, "Details")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenLibraryEventAmountIsNegative() {
        // Arrange
        BigDecimal negativeAmount = new BigDecimal("-0.01");

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new LibraryEvent(EventType.FINE_ASSESSED, "PAT-1", "ITEM-1", EVENT_DATE, negativeAmount, "Details")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenLibraryEventDetailsIsBlank() {
        // Arrange
        String blankDetails = "";

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "ITEM-1", EVENT_DATE, null, blankDetails)
        );
    }

    @Test
    void shouldTrimFieldsAndCompareNotificationRecordsByValue() {
        // Arrange & Act
        Notification first = new Notification("  PAT-1  ", EventType.FINE_PAID, "  Receipt issued  ", EVENT_DATE);
        Notification second = new Notification("PAT-1", EventType.FINE_PAID, "Receipt issued", EVENT_DATE);

        // Assert
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenNotificationHasBlankPatronId() {
        // Arrange
        String blankPatronId = " ";

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Notification(blankPatronId, EventType.ITEM_BORROWED, "Message", EVENT_DATE)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenNotificationHasNullEventType() {
        // Arrange
        EventType nullType = null;

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Notification("PAT-1", nullType, "Message", EVENT_DATE)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenNotificationHasBlankMessage() {
        // Arrange
        String blankMessage = "   ";

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Notification("PAT-1", EventType.ITEM_BORROWED, blankMessage, EVENT_DATE)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenNotificationHasNullDate() {
        // Arrange
        LocalDate nullDate = null;

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new Notification("PAT-1", EventType.ITEM_BORROWED, "Message", nullDate)
        );
    }

    @Test
    void shouldCaptureEventsInOrderAndFilterByEventTypeInAuditLogObserver() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();
        LibraryEvent borrowed = new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed book");
        LibraryEvent returned = new LibraryEvent(EventType.ITEM_RETURNED, "PAT-1", "B-1", EVENT_DATE.plusDays(15), new BigDecimal("0.50"), "Returned late");
        LibraryEvent assessed = new LibraryEvent(EventType.FINE_ASSESSED, "PAT-1", "B-1", EVENT_DATE.plusDays(15), new BigDecimal("0.50"), "Overdue fine");

        // Act
        auditLog.onEvent(borrowed);
        auditLog.onEvent(returned);
        auditLog.onEvent(assessed);

        // Assert
        assertEquals(List.of(borrowed, returned, assessed), auditLog.getEvents());
        assertEquals(List.of(assessed), auditLog.getEventsByType(EventType.FINE_ASSESSED));
    }

    @Test
    void shouldReturnEmptyUnmodifiableListWhenAuditLogHasNoMatchingEventType() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();
        LibraryEvent borrowed = new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed book");
        auditLog.onEvent(borrowed);

        // Act
        List<LibraryEvent> paidEvents = auditLog.getEventsByType(EventType.FINE_PAID);

        // Assert
        assertTrue(paidEvents.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> paidEvents.add(borrowed));
    }

    @Test
    void shouldReturnUnmodifiableSnapshotFromAuditLogGetEvents() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();
        LibraryEvent borrowed = new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed book");
        auditLog.onEvent(borrowed);
        List<LibraryEvent> snapshot = auditLog.getEvents();

        // Act & Assert
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(borrowed));
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenAuditLogReceivesNullEvent() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> auditLog.onEvent(null)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenAuditLogFiltersByNullEventType() {
        // Arrange
        AuditLogObserver auditLog = new AuditLogObserver();

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> auditLog.getEventsByType(null)
        );
    }

    @Test
    void shouldGenerateStructuredNotificationsForAllFourEventTypes() {
        // Arrange
        NotificationObserver observer = new NotificationObserver();
        LibraryEvent borrowed = new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed Effective Java");
        LibraryEvent returned = new LibraryEvent(EventType.ITEM_RETURNED, "PAT-1", "B-1", EVENT_DATE.plusDays(15), new BigDecimal("0.50"), "Returned Effective Java");
        LibraryEvent assessed = new LibraryEvent(EventType.FINE_ASSESSED, "PAT-1", "B-1", EVENT_DATE.plusDays(15), new BigDecimal("0.50"), "Late fee charged");
        LibraryEvent paid = new LibraryEvent(EventType.FINE_PAID, "PAT-1", null, EVENT_DATE.plusDays(16), new BigDecimal("0.50"), "Fine paid in full");

        // Act
        observer.onEvent(borrowed);
        observer.onEvent(returned);
        observer.onEvent(assessed);
        observer.onEvent(paid);
        List<Notification> notifications = observer.getNotifications();

        // Assert
        assertEquals(4, notifications.size());
        assertTrue(notifications.get(0).message().contains("Item Borrowed") && notifications.get(0).message().contains("B-1"));
        assertTrue(notifications.get(1).message().contains("Item Returned") && notifications.get(1).message().contains("$0.50"));
        assertTrue(notifications.get(2).message().contains("Fine Assessed") && notifications.get(2).message().contains("$0.50"));
        assertTrue(notifications.get(3).message().contains("Fine Paid") && notifications.get(3).message().contains("$0.50"));
    }

    @Test
    void shouldFilterNotificationsForTargetPatronUsingStream() {
        // Arrange
        NotificationObserver observer = new NotificationObserver();
        observer.onEvent(new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed Book 1"));
        observer.onEvent(new LibraryEvent(EventType.ITEM_BORROWED, "PAT-2", "D-1", EVENT_DATE, null, "Borrowed DVD 1"));
        observer.onEvent(new LibraryEvent(EventType.FINE_PAID, "PAT-1", null, EVENT_DATE.plusDays(5), new BigDecimal("1.00"), "Paid fine"));

        // Act
        List<Notification> pat1Notifications = observer.getNotificationsForPatron("  PAT-1  ");

        // Assert
        assertEquals(2, pat1Notifications.size());
        assertTrue(pat1Notifications.stream().allMatch(n -> n.patronId().equals("PAT-1")));
    }

    @Test
    void shouldReturnEmptyUnmodifiableListWhenPatronHasNoNotifications() {
        // Arrange
        NotificationObserver observer = new NotificationObserver();
        observer.onEvent(new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed Book 1"));

        // Act
        List<Notification> unknownPatronNotifications = observer.getNotificationsForPatron("PAT-999");

        // Assert
        assertTrue(unknownPatronNotifications.isEmpty());
        assertThrows(
                UnsupportedOperationException.class,
                () -> unknownPatronNotifications.add(new Notification("PAT-999", EventType.FINE_PAID, "Test", EVENT_DATE))
        );
    }

    @Test
    void shouldReturnUnmodifiableSnapshotFromNotificationObserverGetNotifications() {
        // Arrange
        NotificationObserver observer = new NotificationObserver();
        observer.onEvent(new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed Book 1"));
        List<Notification> snapshot = observer.getNotifications();

        // Act & Assert
        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.add(new Notification("PAT-1", EventType.FINE_PAID, "Test", EVENT_DATE))
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenNotificationObserverReceivesNullEvent() {
        // Arrange
        NotificationObserver observer = new NotificationObserver();

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> observer.onEvent(null)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenFilteringNotificationsWithBlankPatronId() {
        // Arrange
        NotificationObserver observer = new NotificationObserver();

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> observer.getNotificationsForPatron("   ")
        );
    }

    @Test
    void shouldSupportLambdaImplementationOfLibraryObserverFunctionalInterface() {
        // Arrange
        List<LibraryEvent> captured = new ArrayList<>();
        LibraryObserver lambdaObserver = captured::add;
        LibraryEvent event = new LibraryEvent(EventType.ITEM_BORROWED, "PAT-1", "B-1", EVENT_DATE, null, "Borrowed via lambda test");

        // Act
        lambdaObserver.onEvent(event);

        // Assert
        assertEquals(List.of(event), captured);
    }
}
