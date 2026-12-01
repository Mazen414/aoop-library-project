package com.library.repository;

import com.library.model.item.LibraryItem;

import java.util.List;
import java.util.Optional;

/**
 * Segregated persistence contract for {@link LibraryItem} catalog storage.
 */
public interface ItemRepository {

    void save(LibraryItem item);

    Optional<LibraryItem> findById(String id);

    boolean existsById(String id);

    List<LibraryItem> findAll();
}
