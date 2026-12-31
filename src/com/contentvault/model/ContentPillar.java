package com.contentvault.model;

/** A long-term theme that content should support. */
public class ContentPillar extends Label {

    @Override
    public String getKindName() { return "content pillar"; }

    @Override
    public Label copy() { return fill(new ContentPillar(), this); }
}
