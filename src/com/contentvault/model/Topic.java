package com.contentvault.model;

/** A subject. A topic with a parent is a subtopic. */
public class Topic extends Label {

    private Topic parent;

    @Override
    public String getKindName() { return isSubtopic() ? "subtopic" : "topic"; }

    @Override
    public Label copy() { return fill(new Topic(), this); }

    @Override
    public void copyStateFrom(Label other) {
        super.copyStateFrom(other);
        parent = ((Topic) other).parent;
    }

    public Topic getParent() { return parent; }
    public void setParent(Topic parent) { this.parent = parent; }

    public boolean isSubtopic() { return parent != null; }
}
