package com.contentvault.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Merge sort: splits the list in half, sorts each half, then merges them.
 *
 * <p>Chosen because it always takes O(n log n) time, even on data that is
 * already sorted, and because it is stable. Stable means equal items keep
 * their order, so sorting by date and then by priority gives the expected
 * result. The cost is O(n) extra memory for the merge step.
 */
public final class MergeSort {

    private MergeSort() {
    }

    /** Returns a new sorted list. The original list is not changed. */
    public static <T> List<T> sort(List<T> items, Comparator<? super T> order) {
        List<T> sorted = new ArrayList<>(items);
        List<T> buffer = new ArrayList<>(items);
        sort(sorted, buffer, 0, sorted.size() - 1, order);
        return sorted;
    }

    private static <T> void sort(List<T> list, List<T> buffer, int low, int high, Comparator<? super T> order) {
        if (low >= high) {
            return; // One item or none is already sorted.
        }
        int middle = low + (high - low) / 2;
        sort(list, buffer, low, middle, order);
        sort(list, buffer, middle + 1, high, order);
        merge(list, buffer, low, middle, high, order);
    }

    private static <T> void merge(List<T> list, List<T> buffer, int low, int middle, int high, Comparator<? super T> order) {
        for (int i = low; i <= high; i++) {
            buffer.set(i, list.get(i));
        }
        int left = low;
        int right = middle + 1;
        for (int target = low; target <= high; target++) {
            // Taking from the left on a tie is what keeps the sort stable.
            boolean takeLeft = right > high
                    || (left <= middle && order.compare(buffer.get(left), buffer.get(right)) <= 0);
            list.set(target, takeLeft ? buffer.get(left++) : buffer.get(right++));
        }
    }
}
