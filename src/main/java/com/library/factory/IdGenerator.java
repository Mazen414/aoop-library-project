package com.library.factory;

/**
 * Functional abstraction for generating unique, deterministic entity identifiers
 * without relying on static mutable counters or random state.
 */
@FunctionalInterface
public interface IdGenerator {

    /**
     * Generates the next non-blank identifier string.
     *
     * @return next generated identifier
     */
    String nextId();
}
