package com.library.repository;

import com.library.model.patron.Patron;

import java.util.List;
import java.util.Optional;

/**
 * Segregated persistence contract for registered {@link Patron} storage.
 */
public interface PatronRepository {

    void save(Patron patron);

    Optional<Patron> findById(String id);

    boolean existsById(String id);

    List<Patron> findAll();
}
