package com.contentvault.model;

/** The kind of source a research record describes. */
public enum ResearchType implements Choice {
    ARTICLE("Article"),
    WEBSITE("Website"),
    COMPETITOR("Competitor content"),
    SOCIAL_POST("Social media post"),
    STATISTIC("Statistic"),
    INDUSTRY_REPORT("Industry report"),
    CASE_STUDY("Case study"),
    SCREENSHOT("Screenshot"),
    DOCUMENT("Research document");

    private final String label;

    ResearchType(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }
}
