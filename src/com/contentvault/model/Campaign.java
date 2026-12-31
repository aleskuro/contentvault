package com.contentvault.model;

import java.time.LocalDate;

/** A marketing push that groups related content between two dates. */
public class Campaign extends Label {

    private String goal = "";
    private CampaignStatus status = CampaignStatus.PLANNED;
    private LocalDate startDate;
    private LocalDate endDate;

    @Override
    public String getKindName() { return "campaign"; }

    @Override
    public Label copy() { return fill(new Campaign(), this); }

    @Override
    public void copyStateFrom(Label other) {
        super.copyStateFrom(other);
        Campaign source = (Campaign) other;
        goal = source.goal;
        status = source.status;
        startDate = source.startDate;
        endDate = source.endDate;
    }

    public String getGoal() { return goal; }
    public void setGoal(String goal) { this.goal = goal; }

    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
}
