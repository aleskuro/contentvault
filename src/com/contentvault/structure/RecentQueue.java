package com.contentvault.structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * A queue that keeps only the newest items. New items join at the back, and
 * when the queue is full the oldest one leaves from the front (first in,
 * first out). Used for recently added and recently viewed ideas.
 */
public class RecentQueue<T> {

    private final Queue<T> items = new LinkedList<>();
    private final int capacity;

    public RecentQueue(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be at least 1");
        }
        this.capacity = capacity;
    }

    /** Adds an item at the back. An item that is already queued moves to the back. */
    public void add(T item) {
        items.remove(item);
        items.offer(item);
        if (items.size() > capacity) {
            items.poll();
        }
    }

    public void remove(T item) {
        items.remove(item);
    }

    public int size() {
        return items.size();
    }

    public List<T> newestFirst() {
        List<T> list = new ArrayList<>(items);
        Collections.reverse(list);
        return list;
    }
}
