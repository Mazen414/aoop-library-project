package com.library.factory;

import com.library.exception.InvalidLibraryArgumentException;
import com.library.model.item.Book;
import com.library.model.item.Dvd;
import com.library.model.item.Magazine;
import com.library.model.patron.Faculty;
import com.library.model.patron.Student;
import com.library.strategy.CappedFineDecorator;
import com.library.strategy.FineCalculationStrategy;
import com.library.strategy.GracePeriodFineDecorator;
import com.library.strategy.LinearFineStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryFactoryTest {

    @Test
    void shouldGenerateSequentialIdsStartingAtOneWithTrimmedPrefix() {
        // Arrange
        SequentialIdGenerator generator = new SequentialIdGenerator("  BOOK  ");

        // Act
        String firstId = generator.nextId();
        String secondId = generator.nextId();
        String thirdId = generator.nextId();

        // Assert
        assertEquals("BOOK-1", firstId);
        assertEquals("BOOK-2", secondId);
        assertEquals("BOOK-3", thirdId);
    }

    @Test
    void shouldKeepCountersIsolatedAcrossIndependentSequentialIdGeneratorInstances() {
        // Arrange
        IdGenerator firstGenerator = new SequentialIdGenerator("ITEM");
        IdGenerator secondGenerator = new SequentialIdGenerator("ITEM");
        firstGenerator.nextId();
        firstGenerator.nextId();

        // Act
        String firstFromSecondGenerator = secondGenerator.nextId();

        // Assert
        assertEquals("ITEM-1", firstFromSecondGenerator);
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenSequentialIdGeneratorPrefixIsNull() {
        // Arrange
        String nullPrefix = null;

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new SequentialIdGenerator(nullPrefix)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenSequentialIdGeneratorPrefixIsBlank() {
        // Arrange
        String blankPrefix = "   ";

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new SequentialIdGenerator(blankPrefix)
        );
    }

    @Test
    void shouldConsiderTwoSequentialIdGeneratorsEqualWhenPrefixAndCounterMatch() {
        // Arrange
        SequentialIdGenerator first = new SequentialIdGenerator("PAT");
        SequentialIdGenerator second = new SequentialIdGenerator("PAT");
        first.nextId();
        second.nextId();

        // Act & Assert
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertTrue(first.toString().contains("PAT") && first.toString().contains("1"));
    }

    @Test
    void shouldConsiderTwoSequentialIdGeneratorsNotEqualWhenCountersDiffer() {
        // Arrange
        SequentialIdGenerator first = new SequentialIdGenerator("PAT");
        SequentialIdGenerator second = new SequentialIdGenerator("PAT");
        first.nextId();

        // Act & Assert
        assertNotEquals(first, second);
    }

    @Test
    void shouldCreateBookWithGeneratedIdAndMatchingFields() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("BOOK"));

        // Act
        Book book = factory.createBook("Effective Java", "Joshua Bloch", "978-0134685991");

        // Assert
        assertEquals(new Book("BOOK-1", "Effective Java", "Joshua Bloch", "978-0134685991"), book);
    }

    @Test
    void shouldCreateDvdWithGeneratedIdAndMatchingFields() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("DVD"));

        // Act
        Dvd dvd = factory.createDvd("Inception", "Christopher Nolan", 148);

        // Assert
        assertEquals(new Dvd("DVD-1", "Inception", "Christopher Nolan", 148), dvd);
    }

    @Test
    void shouldCreateMagazineWithGeneratedIdAndMatchingFields() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("MAG"));

        // Act
        Magazine magazine = factory.createMagazine("Java Magazine", 42, "Oracle Press");

        // Assert
        assertEquals(new Magazine("MAG-1", "Java Magazine", 42, "Oracle Press"), magazine);
    }

    @Test
    void shouldIncrementIdsAcrossDifferentItemTypesCreatedBySameFactory() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("ITEM"));

        // Act
        Book book = factory.createBook("Clean Code", "Robert Martin", "978-0132350884");
        Dvd dvd = factory.createDvd("Interstellar", "Christopher Nolan", 169);
        Magazine magazine = factory.createMagazine("ACM Queue", 12, "ACM");

        // Assert
        assertEquals("ITEM-1", book.getId());
        assertEquals("ITEM-2", dvd.getId());
        assertEquals("ITEM-3", magazine.getId());
    }

    @Test
    void shouldSupportCustomLambdaIdGeneratorInLibraryItemFactory() {
        // Arrange
        IdGenerator customGenerator = () -> "CUSTOM-BOOK-99";
        LibraryItemFactory factory = new LibraryItemFactory(customGenerator);

        // Act
        Book book = factory.createBook("Design Patterns", "Gamma et al.", "978-0201633610");

        // Assert
        assertEquals("CUSTOM-BOOK-99", book.getId());
    }

    @Test
    void shouldNotConsumeIdWhenItemCreationFailsValidation() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("ITEM"));

        // Act
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createBook("   ", "Author", "123")
        );
        Book validBook = factory.createBook("Clean Architecture", "Robert Martin", "978-0134494166");

        // Assert
        assertEquals("ITEM-1", validBook.getId());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenLibraryItemFactoryReceivesNullIdGenerator() {
        // Arrange
        IdGenerator nullGenerator = null;

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new LibraryItemFactory(nullGenerator)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCreateBookReceivesBlankAuthor() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("ITEM"));

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createBook("Effective Java", " ", "978-0134685991")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCreateDvdReceivesNonPositiveDuration() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("ITEM"));

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createDvd("Inception", "Christopher Nolan", 0)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCreateMagazineReceivesNonPositiveIssueNumber() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(new SequentialIdGenerator("ITEM"));

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createMagazine("Java Magazine", -1, "Oracle Press")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCustomIdGeneratorReturnsBlankId() {
        // Arrange
        LibraryItemFactory factory = new LibraryItemFactory(() -> "   ");

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createBook("Clean Code", "Robert Martin", "978-0132350884")
        );
    }

    @Test
    void shouldCreateStudentWithGeneratedIdAndWiredFineStrategy() {
        // Arrange
        FineCalculationStrategy strategy = new LinearFineStrategy();
        PatronFactory factory = new PatronFactory(new SequentialIdGenerator("PAT"), strategy);

        // Act
        Student student = factory.createStudent("Alice", "alice@uni.edu");

        // Assert
        assertEquals(new Student("PAT-1", "Alice", "alice@uni.edu", strategy), student);
        assertEquals(new BigDecimal("1.50"), student.calculateOverdueFine(3L));
    }

    @Test
    void shouldCreateFacultyWithGeneratedIdAndWiredDecoratedFineStrategy() {
        // Arrange
        FineCalculationStrategy decoratedStrategy = new CappedFineDecorator(
                new GracePeriodFineDecorator(new LinearFineStrategy(), 2L),
                new BigDecimal("2.00")
        );
        PatronFactory factory = new PatronFactory(new SequentialIdGenerator("PAT"), decoratedStrategy);

        // Act
        Faculty faculty = factory.createFaculty("Dr. Bob", "bob@uni.edu");

        // Assert
        assertEquals(new Faculty("PAT-1", "Dr. Bob", "bob@uni.edu", decoratedStrategy), faculty);
        assertEquals(new BigDecimal("0.00"), faculty.calculateOverdueFine(2L));
        assertEquals(new BigDecimal("0.75"), faculty.calculateOverdueFine(5L));
        assertEquals(new BigDecimal("2.00"), faculty.calculateOverdueFine(20L));
    }

    @Test
    void shouldIncrementIdsAcrossStudentAndFacultyCreatedBySameFactory() {
        // Arrange
        PatronFactory factory = new PatronFactory(new SequentialIdGenerator("PAT"), new LinearFineStrategy());

        // Act
        Student student = factory.createStudent("Alice", "alice@uni.edu");
        Faculty faculty = factory.createFaculty("Dr. Bob", "bob@uni.edu");

        // Assert
        assertEquals("PAT-1", student.getId());
        assertEquals("PAT-2", faculty.getId());
    }

    @Test
    void shouldNotConsumeIdWhenPatronCreationFailsValidation() {
        // Arrange
        PatronFactory factory = new PatronFactory(new SequentialIdGenerator("PAT"), new LinearFineStrategy());

        // Act
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createStudent(" ", "alice@uni.edu")
        );
        Student validStudent = factory.createStudent("Alice", "alice@uni.edu");

        // Assert
        assertEquals("PAT-1", validStudent.getId());
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenPatronFactoryReceivesNullIdGenerator() {
        // Arrange
        FineCalculationStrategy strategy = new LinearFineStrategy();

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new PatronFactory(null, strategy)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenPatronFactoryReceivesNullFineStrategy() {
        // Arrange
        IdGenerator generator = new SequentialIdGenerator("PAT");

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> new PatronFactory(generator, null)
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCreateStudentReceivesBlankName() {
        // Arrange
        PatronFactory factory = new PatronFactory(new SequentialIdGenerator("PAT"), new LinearFineStrategy());

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createStudent("", "alice@uni.edu")
        );
    }

    @Test
    void shouldThrowInvalidLibraryArgumentExceptionWhenCreateFacultyReceivesBlankEmail() {
        // Arrange
        PatronFactory factory = new PatronFactory(new SequentialIdGenerator("PAT"), new LinearFineStrategy());

        // Act & Assert
        assertThrows(
                InvalidLibraryArgumentException.class,
                () -> factory.createFaculty("Dr. Bob", "   ")
        );
    }
}
