package com.contentvault.algorithm;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Linear search: checks every item in turn, O(n).
 *
 * <p>Needed for partial matches. A word in the middle of a title can be
 * anywhere in a sorted list, so binary search cannot find it.
 */
public final class LinearSearch {

    private LinearSearch() {
    }

    public static <T> List<T> findAll(List<T> items, Predicate<? super T> matches) {
        List<T> found = new ArrayList<>();
        for (T item : items) {
            if (matches.test(item)) {
                found.add(item);
            }
        }
        return found;
    }
}
