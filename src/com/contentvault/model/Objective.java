package com.contentvault.model;

/** What the content is meant to achieve. */
public enum Objective implements Choice {
    AWARENESS("Awareness"),
    ENGAGEMENT("Engagement"),
    EDUCATION("Education"),
    AUTHORITY("Authority"),
    COMMUNITY("Community"),
    LEADS("Lead generation"),
    CONVERSION("Conversion"),
    RETENTION("Retention");

    private final String label;

    Objective(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }
}
