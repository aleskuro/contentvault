package com.contentvault.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** A content idea, from the first rough note to the published piece. */
public class Idea extends VaultItem {

    private int number;
    private IdeaStatus status = IdeaStatus.INBOX;
    /** Where the idea goes back to when it leaves the archive. */
    private IdeaStatus previousStatus;
    private Priority priority = Priority.NONE;
    /** Order inside a board column. Fractional, so moving a card changes one record. */
    private double position;

    private Category category;
    private Platform platform;
    private ContentFormat format;
    private Objective objective;

    private String targetAudience = "";
    private String coreMessage = "";
    private String audienceProblem = "";
    private String angle = "";
    private String hook = "";
    private final List<String> alternativeHooks = new ArrayList<>();
    private final List<String> talkingPoints = new ArrayList<>();
    private String outline = "";
    private String script = "";
    private String caption = "";
    private String callToAction = "";
    private String notes = "";

    /** Expected work in hours, or null when nobody has estimated it. */
    private Integer effortHours;
    private LocalDate dueDate;
    private LocalDate publishDate;
    private LocalTime publishTime;
    private LocalDateTime publishedAt;

    private final List<ContentPillar> pillars = new ArrayList<>();
    private final List<Topic> topics = new ArrayList<>();
    private final List<Campaign> campaigns = new ArrayList<>();
    private final List<Resource> resources = new ArrayList<>();
    private final List<ResearchRecord> research = new ArrayList<>();

    public Idea() {
    }

    public Idea(String title) {
        setTitle(title);
    }

    /** Makes a copy that is used as a snapshot for undo and for change history. */
    public Idea(Idea other) {
        setId(other.getId());
        copyStateFrom(other);
    }

    /** Takes over every value of another idea except its ID. */
    public final void copyStateFrom(Idea other) {
        copyItemStateFrom(other);
        number = other.number;
        status = other.status;
        previousStatus = other.previousStatus;
        priority = other.priority;
        position = other.position;
        category = other.category;
        platform = other.platform;
        format = other.format;
        objective = other.objective;
        targetAudience = other.targetAudience;
        coreMessage = other.coreMessage;
        audienceProblem = other.audienceProblem;
        angle = other.angle;
        hook = other.hook;
        setAlternativeHooks(other.alternativeHooks);
        setTalkingPoints(other.talkingPoints);
        outline = other.outline;
        script = other.script;
        caption = other.caption;
        callToAction = other.callToAction;
        notes = other.notes;
        effortHours = other.effortHours;
        dueDate = other.dueDate;
        publishDate = other.publishDate;
        publishTime = other.publishTime;
        publishedAt = other.publishedAt;
        setPillars(other.pillars);
        setTopics(other.topics);
        setCampaigns(other.campaigns);
        setResources(other.resources);
        setResearch(other.research);
    }

    @Override
    public VaultItem snapshot() { return new Idea(this); }

    @Override
    public void restoreFrom(VaultItem snapshot) { copyStateFrom((Idea) snapshot); }

    @Override
    public ItemKind getKind() { return ItemKind.IDEA; }

    @Override
    public String getTypeLabel() { return getKey(); }

    @Override
    public boolean isArchived() { return status == IdeaStatus.ARCHIVED; }

    @Override
    public List<SearchField> getSearchFields() {
        List<SearchField> fields = new ArrayList<>();
        fields.add(new SearchField("Description", getDescription()));
        fields.add(new SearchField("Hook", hook + "\n" + String.join("\n", alternativeHooks)));
        fields.add(new SearchField("Script", script + "\n" + outline + "\n" + String.join("\n", talkingPoints)));
        fields.add(new SearchField("Caption", caption + "\n" + callToAction));
        fields.add(new SearchField("Notes", notes));
        fields.add(new SearchField("Strategy", String.join("\n", coreMessage, angle, audienceProblem, targetAudience)));
        fields.add(new SearchField("Tags", tagNames(getTags())));
        List<String> topicNames = new ArrayList<>();
        for (Topic topic : topics) {
            topicNames.add(topic.getName());
        }
        fields.add(new SearchField("Topics", String.join(", ", topicNames)));
        fields.add(new SearchField("ID", getKey()));
        return fields;
    }

    /** The ID people see, such as "CV-42". */
    public String getKey() { return "CV-" + number; }

    /** True when the due date has passed and the work is not finished. */
    public boolean isOverdue(LocalDate today) {
        return dueDate != null && dueDate.isBefore(today) && status.isOpen() && !isTrashed();
    }

    public int getNumber() { return number; }
    public void setNumber(int number) { this.number = number; }

    public IdeaStatus getStatus() { return status; }

    /**
     * Changes the stage and keeps the dates that depend on it correct: the
     * publishing date is set on entering Published, and the old stage is
     * remembered on entering the archive.
     */
    public void changeStatus(IdeaStatus next) {
        if (next == status) {
            return;
        }
        previousStatus = next == IdeaStatus.ARCHIVED ? status : null;
        if (next == IdeaStatus.PUBLISHED && publishedAt == null) {
            publishedAt = LocalDateTime.now();
        } else if (next.isOpen()) {
            publishedAt = null;
        }
        status = next;
    }

    /** Sets the stage without side effects. Used when loading from the database. */
    public void setStatus(IdeaStatus status) { this.status = status; }

    public IdeaStatus getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(IdeaStatus previousStatus) { this.previousStatus = previousStatus; }

    /** The stage to return to from the archive. */
    public IdeaStatus getStatusBeforeArchive() {
        return previousStatus == null ? IdeaStatus.BACKLOG : previousStatus;
    }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }

    public double getPosition() { return position; }
    public void setPosition(double position) { this.position = position; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public Platform getPlatform() { return platform; }
    public void setPlatform(Platform platform) { this.platform = platform; }

    public ContentFormat getFormat() { return format; }
    public void setFormat(ContentFormat format) { this.format = format; }

    public Objective getObjective() { return objective; }
    public void setObjective(Objective objective) { this.objective = objective; }

    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }

    public String getCoreMessage() { return coreMessage; }
    public void setCoreMessage(String coreMessage) { this.coreMessage = coreMessage; }

    public String getAudienceProblem() { return audienceProblem; }
    public void setAudienceProblem(String audienceProblem) { this.audienceProblem = audienceProblem; }

    public String getAngle() { return angle; }
    public void setAngle(String angle) { this.angle = angle; }

    public String getHook() { return hook; }
    public void setHook(String hook) { this.hook = hook; }

    public List<String> getAlternativeHooks() { return alternativeHooks; }
    public void setAlternativeHooks(List<String> hooks) { replace(alternativeHooks, hooks); }

    public List<String> getTalkingPoints() { return talkingPoints; }
    public void setTalkingPoints(List<String> points) { replace(talkingPoints, points); }

    public String getOutline() { return outline; }
    public void setOutline(String outline) { this.outline = outline; }

    public String getScript() { return script; }
    public void setScript(String script) { this.script = script; }

    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }

    public String getCallToAction() { return callToAction; }
    public void setCallToAction(String callToAction) { this.callToAction = callToAction; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Integer getEffortHours() { return effortHours; }
    public void setEffortHours(Integer effortHours) { this.effortHours = effortHours; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDate getPublishDate() { return publishDate; }

    /** A time means nothing without a date, so clearing the date clears both. */
    public void setPublishDate(LocalDate publishDate) {
        this.publishDate = publishDate;
        if (publishDate == null) {
            publishTime = null;
        }
    }

    public LocalTime getPublishTime() { return publishTime; }
    public void setPublishTime(LocalTime publishTime) { this.publishTime = publishTime; }

    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }

    public List<ContentPillar> getPillars() { return pillars; }
    public void setPillars(List<ContentPillar> newPillars) { replace(pillars, newPillars); }

    /** Topics and subtopics together. */
    public List<Topic> getTopics() { return topics; }
    public void setTopics(List<Topic> newTopics) { replace(topics, newTopics); }

    public List<Campaign> getCampaigns() { return campaigns; }
    public void setCampaigns(List<Campaign> newCampaigns) { replace(campaigns, newCampaigns); }

    /** Linked resources, including any that are in the trash. */
    public List<Resource> getResources() { return resources; }
    public void setResources(List<Resource> newResources) { replace(resources, newResources); }

    /** Linked research, including any that is in the trash. */
    public List<ResearchRecord> getResearch() { return research; }
    public void setResearch(List<ResearchRecord> newResearch) { replace(research, newResearch); }

    /** Reads one of the versioned text fields by name. */
    public String getDraftText(DraftField field) {
        return switch (field) {
            case SCRIPT -> script;
            case OUTLINE -> outline;
            case CAPTION -> caption;
            case HOOK -> hook;
        };
    }

    public void setDraftText(DraftField field, String text) {
        switch (field) {
            case SCRIPT -> script = text;
            case OUTLINE -> outline = text;
            case CAPTION -> caption = text;
            case HOOK -> hook = text;
        }
    }
}
