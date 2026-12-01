package com.library.repository;

import com.library.model.patron.Patron;
import com.library.util.Validation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory {@link PatronRepository} backed by a {@link LinkedHashMap} keyed by immutable patron ID
 * so mutable fine balances and payment histories never break map lookup integrity.
 */
public final class InMemoryPatronRepository implements PatronRepository {

    private final Map<String, Patron> patrons;

    public InMemoryPatronRepository() {
        this.patrons = new LinkedHashMap<>();
    }

    @Override
    public void save(Patron patron) {
        Validation.requireNonNull(patron, "patron");
        patrons.put(patron.getId(), patron);
    }

    @Override
    public Optional<Patron> findById(String id) {
        String validId = Validation.requireNonBlank(id, "id");
        return Optional.ofNullable(patrons.get(validId));
    }

    @Override
    public boolean existsById(String id) {
        String validId = Validation.requireNonBlank(id, "id");
        return patrons.containsKey(validId);
    }

    @Override
    public List<Patron> findAll() {
        return List.copyOf(patrons.values());
    }
}
