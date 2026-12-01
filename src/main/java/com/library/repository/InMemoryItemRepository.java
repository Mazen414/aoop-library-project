package com.library.repository;

import com.library.model.item.LibraryItem;
import com.library.util.Validation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory {@link ItemRepository} backed by a {@link LinkedHashMap} keyed by immutable item ID
 * so mutable item state (availability) never breaks map lookup integrity.
 */
public final class InMemoryItemRepository implements ItemRepository {

    private final Map<String, LibraryItem> items;

    public InMemoryItemRepository() {
        this.items = new LinkedHashMap<>();
    }

    @Override
    public void save(LibraryItem item) {
        Validation.requireNonNull(item, "item");
        items.put(item.getId(), item);
    }

    @Override
    public Optional<LibraryItem> findById(String id) {
        String validId = Validation.requireNonBlank(id, "id");
        return Optional.ofNullable(items.get(validId));
    }

    @Override
    public boolean existsById(String id) {
        String validId = Validation.requireNonBlank(id, "id");
        return items.containsKey(validId);
    }

    @Override
    public List<LibraryItem> findAll() {
        return List.copyOf(items.values());
    }
}
