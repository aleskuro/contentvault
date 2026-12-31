package com.contentvault.model;

/** Where a campaign is in its life. */
public enum CampaignStatus implements Choice {
    PLANNED("Planned"),
    ACTIVE("Active"),
    COMPLETED("Completed");

    private final String label;

    CampaignStatus(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }
}
