package com.library.service;

import com.library.model.patron.Patron;

import java.util.List;

/**
 * Segregated service contract for patron registration and lookup.
 */
public interface PatronService {

    void registerPatron(Patron patron);

    Patron findPatronById(String patronId);

    List<Patron> getAllPatrons();
}
