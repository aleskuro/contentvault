package com.contentvault.model;

/** Parent of everything used to group content: a name, a description and a colour. */
public abstract class Label extends BaseEntity {

    private String name = "";
    private String description = "";
    private LabelColor color = LabelColor.SLATE;

    /** What to call this kind of label in messages, for example "category". */
    public abstract String getKindName();

    /** Makes an unsaved copy with the same values. */
    public abstract Label copy();

    /** Takes over the values of another label of the same kind, except its ID. */
    public void copyStateFrom(Label other) {
        name = other.name;
        description = other.description;
        color = other.color;
        setCreatedAt(other.getCreatedAt());
        setUpdatedAt(other.getUpdatedAt());
    }

    /** Fills a new label for {@link #copy()}. */
    protected static <T extends Label> T fill(T target, Label source) {
        target.copyStateFrom(source);
        return target;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LabelColor getColor() { return color; }
    public void setColor(LabelColor color) { this.color = color; }

    @Override
    public String toString() { return name; }
}
