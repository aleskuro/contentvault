package com.contentvault.model;

/** A reusable keyword for ideas, resources and research. */
public class Tag extends Label {

    @Override
    public String getKindName() { return "tag"; }

    @Override
    public Label copy() { return fill(new Tag(), this); }
}
