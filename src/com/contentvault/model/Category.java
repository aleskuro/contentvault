package com.contentvault.model;

/** The single main group an idea belongs to. */
public class Category extends Label {

    private String icon = "folder";
    private int position;

    @Override
    public String getKindName() { return "category"; }

    @Override
    public Label copy() { return fill(new Category(), this); }

    @Override
    public void copyStateFrom(Label other) {
        super.copyStateFrom(other);
        Category source = (Category) other;
        icon = source.icon;
        position = source.position;
    }

    /** Name of the icon file shown next to the category. */
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
