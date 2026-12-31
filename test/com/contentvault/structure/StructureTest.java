package com.contentvault.structure;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class StructureTest {

    @Test
    public void recentQueueDropsTheOldestItemFirst() {
        RecentQueue<String> queue = new RecentQueue<>(3);
        for (String item : List.of("a", "b", "c", "d")) {
            queue.add(item);
        }
        assertEquals(List.of("d", "c", "b"), queue.newestFirst());
        assertEquals(3, queue.size());
    }

    @Test
    public void addingAnItemAgainMovesItToTheFront() {
        RecentQueue<String> queue = new RecentQueue<>(3);
        queue.add("a");
        queue.add("b");
        queue.add("a");
        assertEquals(List.of("a", "b"), queue.newestFirst());
        queue.remove("a");
        assertEquals(List.of("b"), queue.newestFirst());
    }

    private static final class Step implements Change {
        private final String name;
        private final List<String> log;

        Step(String name, List<String> log) {
            this.name = name;
            this.log = log;
        }

        @Override
        public String getDescription() { return name; }

        @Override
        public void undo() { log.add("-" + name); }

        @Override
        public void redo() { log.add("+" + name); }
    }

    @Test
    public void undoGoesBackwardsAndRedoForwards() {
        List<String> log = new ArrayList<>();
        UndoStack stack = new UndoStack();
        stack.push(new Step("1", log));
        stack.push(new Step("2", log));
        stack.undo();
        stack.undo();
        assertNull(stack.undo());
        stack.redo();
        assertEquals(List.of("-2", "-1", "+1"), log);
        assertTrue(stack.canUndo());
        assertTrue(stack.canRedo());
        stack.push(new Step("3", log));
        assertFalse("A new change ends the redo history", stack.canRedo());
    }

    @Test
    public void aFailedUndoStaysOnTheStack() {
        UndoStack stack = new UndoStack();
        Change broken = new Change() {
            @Override
            public String getDescription() { return "broken"; }

            @Override
            public void undo() { throw new IllegalStateException(); }

            @Override
            public void redo() { }
        };
        stack.push(broken);
        try {
            stack.undo();
            fail();
        } catch (IllegalStateException expected) {
            assertSame(broken, stack.peek());
        }
    }

    @Test
    public void undoStackForgetsVeryOldChanges() {
        UndoStack stack = new UndoStack();
        for (int i = 0; i < 150; i++) {
            stack.push(new Step(String.valueOf(i), new ArrayList<>()));
        }
        int undone = 0;
        while (stack.undo() != null) {
            undone++;
        }
        assertEquals(100, undone);
    }
}
