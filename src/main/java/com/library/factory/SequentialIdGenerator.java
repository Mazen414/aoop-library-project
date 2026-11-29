package com.library.factory;

import com.library.util.Validation;

import java.util.Objects;

/**
 * Deterministic {@link IdGenerator} that produces sequential identifiers
 * formatted as {@code PREFIX-1}, {@code PREFIX-2}, and so on using an instance-level counter.
 */
public final class SequentialIdGenerator implements IdGenerator {

    private final String prefix;
    private long counter;

    public SequentialIdGenerator(String prefix) {
        this.prefix = Validation.requireNonBlank(prefix, "prefix");
        this.counter = 0L;
    }

    public String getPrefix() {
        return prefix;
    }

    @Override
    public String nextId() {
        counter++;
        return prefix + "-" + counter;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SequentialIdGenerator that = (SequentialIdGenerator) o;
        return counter == that.counter && Objects.equals(prefix, that.prefix);
    }

    @Override
    public int hashCode() {
        return Objects.hash(prefix, counter);
    }

    @Override
    public String toString() {
        return "SequentialIdGenerator{prefix='" + prefix + "', counter=" + counter + "}";
    }
}
