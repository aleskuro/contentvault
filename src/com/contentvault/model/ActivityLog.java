package com.contentvault.model;

/** One line of history: who did what to which record. */
public class ActivityLog extends BaseEntity {

    private String entityType = "";
    private int entityId;
    private String entityTitle = "";
    private String action = "";
    private String details = "";
    private String actorName = "";

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public int getEntityId() { return entityId; }
    public void setEntityId(int entityId) { this.entityId = entityId; }

    /** The record's title at the time, so history stays readable after a delete. */
    public String getEntityTitle() { return entityTitle; }
    public void setEntityTitle(String entityTitle) { this.entityTitle = entityTitle; }

    /** Past-tense verb such as "created" or "moved to trash". */
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    /** What changed, one change per line. */
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public String getActorName() { return actorName; }
    public void setActorName(String actorName) { this.actorName = actorName; }
}
