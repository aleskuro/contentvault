package com.contentvault.model;

import java.util.LinkedList;
import java.util.List;

/**
 * A group of ideas and resources that someone picked and ordered by hand.
 * The items are linked lists because reordering moves them around the middle.
 */
public class ContentCollection extends Label {

    private String icon = "folder";
    private final List<Idea> ideas = new LinkedList<>();
    private final List<Resource> resources = new LinkedList<>();

    @Override
    public String getKindName() { return "collection"; }

    @Override
    public Label copy() { return fill(new ContentCollection(), this); }

    @Override
    public void copyStateFrom(Label other) {
        super.copyStateFrom(other);
        ContentCollection source = (ContentCollection) other;
        icon = source.icon;
    }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    /** Every idea in order, including any that are in the trash. */
    public List<Idea> getIdeas() { return ideas; }

    public List<Resource> getResources() { return resources; }
}
