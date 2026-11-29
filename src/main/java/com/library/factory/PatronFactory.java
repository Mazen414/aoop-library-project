package com.library.factory;

import com.library.model.patron.Faculty;
import com.library.model.patron.Student;
import com.library.strategy.FineCalculationStrategy;
import com.library.util.Validation;

/**
 * Concrete factory responsible for creating {@link Student} and {@link Faculty} patrons
 * wired with an injected {@link IdGenerator} and default {@link FineCalculationStrategy}.
 */
public final class PatronFactory {

    private final IdGenerator idGenerator;
    private final FineCalculationStrategy defaultFineStrategy;

    public PatronFactory(IdGenerator idGenerator, FineCalculationStrategy defaultFineStrategy) {
        this.idGenerator = Validation.requireNonNull(idGenerator, "idGenerator");
        this.defaultFineStrategy = Validation.requireNonNull(defaultFineStrategy, "defaultFineStrategy");
    }

    public Student createStudent(String name, String email) {
        String validName = Validation.requireNonBlank(name, "name");
        String validEmail = Validation.requireNonBlank(email, "email");
        return new Student(idGenerator.nextId(), validName, validEmail, defaultFineStrategy);
    }

    public Faculty createFaculty(String name, String email) {
        String validName = Validation.requireNonBlank(name, "name");
        String validEmail = Validation.requireNonBlank(email, "email");
        return new Faculty(idGenerator.nextId(), validName, validEmail, defaultFineStrategy);
    }
}
