package com.contentvault.algorithm;

import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Binary search on a sorted list. Each step halves the part left to check, so
 * finding an item among 1,000 takes about 10 steps instead of up to 1,000.
 *
 * <p>The test function says where an item is compared with the target:
 * negative when it comes before, zero when it matches, positive when after.
 */
public final class BinarySearch {

    private BinarySearch() {
    }

    /** Returns the position of any matching item, or -1 when there is none. */
    public static <T> int indexOf(List<T> sorted, ToIntFunction<? super T> test) {
        int low = 0;
        int high = sorted.size() - 1;
        while (low <= high) {
            int middle = low + (high - low) / 2;
            int side = test.applyAsInt(sorted.get(middle));
            if (side == 0) {
                return middle;
            }
            if (side < 0) {
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return -1;
    }

    /**
     * Returns every matching item. Matches sit next to each other in a sorted
     * list, so two searches find the first one and the end of the run.
     */
    public static <T> List<T> findAll(List<T> sorted, ToIntFunction<? super T> test) {
        int from = firstIndex(sorted, test, 0);
        int to = firstIndex(sorted, test, 1);
        return sorted.subList(from, to);
    }

    /** First position whose test result is at least {@code minimum}. */
    private static <T> int firstIndex(List<T> sorted, ToIntFunction<? super T> test, int minimum) {
        int low = 0;
        int high = sorted.size();
        while (low < high) {
            int middle = low + (high - low) / 2;
            if (test.applyAsInt(sorted.get(middle)) < minimum) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }
}
