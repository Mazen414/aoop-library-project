package com.library.service;

import com.library.model.item.LibraryItem;

import java.util.List;

/**
 * Segregated service contract for catalog management and item discovery.
 */
public interface CatalogService {

    void addItem(LibraryItem item);

    LibraryItem findItemById(String itemId);

    List<LibraryItem> getAvailableItems();

    List<LibraryItem> searchItemsByTitle(String keyword);
}
