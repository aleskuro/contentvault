package com.contentvault.structure;

import java.util.Stack;

/**
 * Remembers changes on two stacks. The last change made is the first one
 * undone (last in, first out). Undoing moves a change to the redo stack.
 */
public class UndoStack {

    private static final int LIMIT = 100;

    private final Stack<Change> undoStack = new Stack<>();
    private final Stack<Change> redoStack = new Stack<>();

    /** Records a change that has just been made. */
    public void push(Change change) {
        undoStack.push(change);
        redoStack.clear(); // A new change makes the old "future" meaningless.
        if (undoStack.size() > LIMIT) {
            undoStack.remove(0);
        }
    }

    /** The latest change without undoing it, or null when there is none. */
    public Change peek() { return undoStack.isEmpty() ? null : undoStack.peek(); }

    public boolean canUndo() { return !undoStack.isEmpty(); }

    public boolean canRedo() { return !redoStack.isEmpty(); }

    /** Takes back the latest change and returns it, or returns null when there is none. */
    public Change undo() {
        if (undoStack.isEmpty()) {
            return null;
        }
        Change change = undoStack.peek();
        change.undo(); // If this fails, the change stays on the stack.
        undoStack.pop();
        redoStack.push(change);
        return change;
    }

    public Change redo() {
        if (redoStack.isEmpty()) {
            return null;
        }
        Change change = redoStack.peek();
        change.redo();
        redoStack.pop();
        undoStack.push(change);
        return change;
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
