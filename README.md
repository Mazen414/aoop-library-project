# Library Management System (AOOP Final Project)

A deterministic, pure-domain Java 17 library lending system built with Maven and JUnit 5, designed for Eclipse IDE.

## Project Guarantees
- **No UI / No Console Output:** No `main` method, no `Scanner`, and no `System.out` / `System.err`. All behavior is verified exclusively through JUnit 5 tests.
- **Deterministic Dates:** Every date-dependent operation accepts `java.time.LocalDate` explicitly (never calls `LocalDate.now()`).
- **Canonical Monetary Precision:** All `BigDecimal` monetary values are normalized to scale 2 (`RoundingMode.HALF_UP`).
- **Polymorphism Over Conditionals:** Zero `if/else`, `switch`, or `instanceof` checks on item types or patron types.

---

## Domain Business Rules

| Entity | Subtype | Policy |
| :--- | :--- | :--- |
| `LibraryItem` | `Book` | Loan period = **14 days** |
| `LibraryItem` | `Dvd` | Loan period = **7 days** |
| `LibraryItem` | `Magazine` | Loan period = **3 days** |
| `Patron` | `Student` | Borrowing limit = **3 active loans**, daily overdue fine = **$0.50/day** |
| `Patron` | `Faculty` | Borrowing limit = **10 active loans**, daily overdue fine = **$0.25/day** |

---

## Package Layout

```text
src/main/java/com/library/
├── exception/      # Abstract LibraryException + 10 specific domain exceptions
├── util/           # Validation & scale-2 monetary normalization utilities
├── strategy/       # FineCalculationStrategy, Linear/Tiered strategies & GracePeriod/Capped decorators
├── model/
│   ├── item/       # LibraryItem (abstract), Book, Dvd, Magazine
│   ├── patron/     # Patron (abstract), Student, Faculty, FineAccount (composition), FinePayment (record)
│   └── loan/       # Loan (first-class relationship entity)
├── factory/        # IdGenerator, SequentialIdGenerator, LibraryItemFactory, PatronFactory
├── observer/       # EventType, LibraryEvent, LibraryObserver, AuditLogObserver, Notification, NotificationObserver
├── repository/     # Segregated ItemRepository, PatronRepository, LoanRepository + InMemory implementations
└── service/        # Segregated CatalogService, PatronService, LendingService, FineService + Library
```

---

## Design Patterns Applied

1. **Strategy (`FineCalculationStrategy`):** Encapsulates interchangeable overdue fine formulas (`LinearFineStrategy`, `TieredFineStrategy`) injected into `Patron` so fine policies evolve without modifying `Loan` or `Library`.
2. **Decorator (`FineStrategyDecorator`):** Dynamically composes optional fine modifiers (`GracePeriodFineDecorator`, `CappedFineDecorator`) around any base strategy without subclass explosion.
3. **Factory (`LibraryItemFactory`, `PatronFactory`):** Centralizes type-safe entity creation, input validation, deterministic `IdGenerator` wiring, and default `FineCalculationStrategy` injection without `switch` statements (concrete factories per YAGNI, avoiding redundant single-implementation interfaces).
4. **Observer (`LibraryObserver`):** Decouples `Library` from auditing and notifications via immutable `LibraryEvent` records delivered to `AuditLogObserver`, `NotificationObserver`, or custom lambdas.

*(Singleton and Adapter are intentionally omitted to avoid hidden global test state and unnecessary abstractions.)*

---

## SOLID Principles Mapping

- **Single Responsibility (SRP):** `FineAccount` manages only a patron's balance and payment ledger; `Loan` owns a single lending lifecycle; repositories handle only persistence; observers handle only event reactions; `Library` coordinates workflows.
- **Open/Closed (OCP):** New item types, patron types, fine strategies/decorators, and observers extend the system via new classes without altering `Library` or `Loan`.
- **Liskov Substitution (LSP):** All `LibraryItem`, `Patron`, and `FineCalculationStrategy` implementations honor their base contracts seamlessly without type checks.
- **Interface Segregation (ISP):** Capabilities are split into small interfaces (`CatalogService`, `PatronService`, `LendingService`, `FineService`, entity-specific repositories, and single-method `@FunctionalInterface`s).
- **Dependency Inversion (DIP):** `Library`, `Patron`, and factories depend exclusively on abstractions injected via constructors; `Library` never imports concrete item subtypes, patron subtypes, repositories, strategies, or observers.

---

## Custom Exception Hierarchy

All exceptions extend the abstract unchecked base class `LibraryException extends RuntimeException` (chosen for clean Stream/lambda compatibility and polymorphic contracts):

- `InvalidLibraryArgumentException` — null, blank, or out-of-bounds parameters
- `ItemNotFoundException` — unknown item ID
- `DuplicateItemException` — item ID already exists in catalog
- `ItemNotAvailableException` — item is already checked out
- `PatronNotFoundException` — unknown patron ID
- `DuplicatePatronException` — patron ID already registered
- `BorrowingLimitExceededException` — patron reached active loan limit
- `LoanNotFoundException` — unknown loan ID
- `InvalidLoanOperationException` — returning an already-returned loan or invalid date before borrow date
- `InvalidFinePaymentException` — non-positive payment, zero fine balance, or overpayment

---

## Importing & Running Tests

### Eclipse IDE
1. Go to **File → Import → Maven → Existing Maven Projects**.
2. Select the repository root folder containing `pom.xml` and click **Finish**.
3. Right-click `src/test/java` → **Run As → JUnit Test**.

### Maven CLI
```bash
mvn test
```
