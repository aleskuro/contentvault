package com.contentvault.model;

/** A two-way link between related ideas. Each pair is stored once. */
public record IdeaLink(Idea first, Idea second) {

    public boolean connects(Idea idea) {
        return first == idea || second == idea;
    }

    /** The idea at the other end. */
    public Idea other(Idea idea) {
        return first == idea ? second : first;
    }
}
