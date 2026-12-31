package com.contentvault.view.idea;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.JCheckBox;

import com.contentvault.model.Idea;

/** The ideas that are ticked, shared by all views so that switching the view keeps them. */
public class Selection {

    private final Set<Idea> ideas = new LinkedHashSet<>();
    private final Runnable whenChanged;

    public Selection(Runnable whenChanged) {
        this.whenChanged = whenChanged;
    }

    public boolean contains(Idea idea) { return ideas.contains(idea); }

    public int size() { return ideas.size(); }

    public List<Idea> toList() { return new ArrayList<>(ideas); }

    public void toggle(Idea idea) {
        if (!ideas.remove(idea)) {
            ideas.add(idea);
        }
        whenChanged.run();
    }

    /** Ticks all of these, or none of them if all are ticked already. */
    public void toggleAll(List<Idea> all) {
        if (!ideas.addAll(all)) {
            ideas.removeAll(all);
        }
        whenChanged.run();
    }

    public void clear() {
        ideas.clear();
        whenChanged.run();
    }

    /** Drops ideas that are no longer in the list, without reporting a change. */
    public void keepOnly(List<Idea> visible) {
        ideas.retainAll(new LinkedHashSet<>(visible));
    }

    public JCheckBox checkBoxFor(Idea idea) {
        JCheckBox box = new JCheckBox();
        box.setOpaque(false);
        box.setSelected(contains(idea));
        box.getAccessibleContext().setAccessibleName("Select " + idea.getKey());
        box.addActionListener(event -> toggle(idea));
        return box;
    }
}
