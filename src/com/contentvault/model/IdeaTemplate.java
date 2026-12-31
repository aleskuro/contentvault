package com.contentvault.model;

/** A starting point for new ideas. The content is held in an idea that is never listed. */
public class IdeaTemplate extends BaseEntity {

    private String name = "";
    private String description = "";
    private Idea content = new Idea();

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    /** Values a new idea starts with. Dates and links to other records are left out. */
    public Idea getContent() { return content; }
    public void setContent(Idea content) { this.content = content; }

    @Override
    public String toString() { return name; }
}
