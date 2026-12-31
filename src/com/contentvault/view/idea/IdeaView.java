package com.contentvault.view.idea;

import java.util.List;

import javax.swing.JComponent;
import javax.swing.JPanel;

import com.contentvault.model.Idea;

/** One way of showing a list of ideas on the All Ideas page. */
public interface IdeaView {

    JComponent getComponent();

    void show(List<Idea> ideas);

    /** The idea the keyboard is on, or null. */
    Idea getFocused();

    /** For views with one component per idea, in the same order. */
    static Idea findFocused(JPanel components, List<Idea> ideas) {
        for (int i = 0; i < ideas.size(); i++) {
            if (components.getComponent(i).isFocusOwner()) {
                return ideas.get(i);
            }
        }
        return null;
    }
}
