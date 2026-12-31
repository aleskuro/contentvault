package com.contentvault.view.component;

import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;

import javax.accessibility.AccessibleContext;

/**
 * Lists are drawn anew after every change, which would take the keyboard focus
 * away from the row someone is on. This gives it to the row that replaced it.
 */
public final class FocusKeeper {

    private FocusKeeper() {
    }

    /** Runs work that may replace components inside an area. */
    public static void keep(Container area, Runnable work) {
        Component before = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        boolean inside = before != null && area.isAncestorOf(before);
        work.run();
        if (inside && !area.isAncestorOf(before)) {
            Component successor = findSuccessor(area, before);
            if (successor != null) {
                successor.requestFocusInWindow();
            }
        }
    }

    /** The same kind of component with the same name, or null. */
    static Component findSuccessor(Container area, Component old) {
        for (Component child : area.getComponents()) {
            if (child.getClass() == old.getClass() && child.isVisible() && nameOf(child) != null && nameOf(child).equals(nameOf(old))) {
                return child;
            }
            Component found = child instanceof Container container ? findSuccessor(container, old) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static String nameOf(Component component) {
        AccessibleContext context = component.getAccessibleContext();
        return context == null ? null : context.getAccessibleName();
    }
}
