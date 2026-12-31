package com.contentvault.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A dated item other than an idea's own publication date, such as a filming
 * day or a cross-post. It can belong to an idea or stand alone.
 */
public class CalendarEntry extends BaseEntity {

    private String title = "";
    private EntryType type = EntryType.TASK;
    private LocalDate date = LocalDate.now();
    private LocalTime time;
    private Platform platform;
    private String notes = "";
    private boolean completed;
    private Idea idea;

    public CalendarEntry() {
    }

    /** Makes a copy, used to go back when an edit is not valid. */
    public CalendarEntry(CalendarEntry other) {
        setId(other.getId());
        copyStateFrom(other);
    }

    public final void copyStateFrom(CalendarEntry other) {
        title = other.title;
        type = other.type;
        date = other.date;
        time = other.time;
        platform = other.platform;
        notes = other.notes;
        completed = other.completed;
        idea = other.idea;
        setCreatedAt(other.getCreatedAt());
        setUpdatedAt(other.getUpdatedAt());
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public EntryType getType() { return type; }
    public void setType(EntryType type) { this.type = type; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }

    public Platform getPlatform() { return platform; }
    public void setPlatform(Platform platform) { this.platform = platform; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public Idea getIdea() { return idea; }
    public void setIdea(Idea idea) { this.idea = idea; }
}
