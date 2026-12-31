package com.contentvault.controller;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.contentvault.model.Attachment;
import com.contentvault.model.Choice;
import com.contentvault.model.Idea;
import com.contentvault.model.Label;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.VaultItem;

/** Compares two versions of an item and writes the differences in plain words, one per line. */
final class ChangeDescriber {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final List<String> lines = new ArrayList<>();

    private ChangeDescriber() {
    }

    static String describe(VaultItem before, VaultItem after) {
        ChangeDescriber changes = new ChangeDescriber();
        changes.value("Title", before.getTitle(), after.getTitle());
        if (before instanceof Idea old && after instanceof Idea now) {
            changes.compareIdeas(old, now);
        } else if (before instanceof Resource old && after instanceof Resource now) {
            changes.value("Type", old.getType(), now.getType());
            changes.text("content", old.getBody(), now.getBody());
            changes.text("link", old.getUrl(), now.getUrl());
            changes.text("file", old.getFile(), now.getFile());
        } else if (before instanceof ResearchRecord old && after instanceof ResearchRecord now) {
            changes.value("Type", old.getType(), now.getType());
            changes.value("Published", old.getPublishedOn(), now.getPublishedOn());
            changes.text("link", old.getUrl(), now.getUrl());
            changes.text("source", old.getSource(), now.getSource());
            changes.text("notes", old.getNotes(), now.getNotes());
            changes.text("key findings", old.getKeyFindings(), now.getKeyFindings());
            changes.items("file", old.getAttachments(), now.getAttachments());
        }
        changes.text("description", before.getDescription(), after.getDescription());
        changes.items("tag", before.getTags(), after.getTags());
        return String.join("\n", changes.lines);
    }

    private void compareIdeas(Idea old, Idea now) {
        value("Status", old.getStatus(), now.getStatus());
        value("Priority", old.getPriority(), now.getPriority());
        value("Category", old.getCategory(), now.getCategory());
        value("Platform", old.getPlatform(), now.getPlatform());
        value("Format", old.getFormat(), now.getFormat());
        value("Objective", old.getObjective(), now.getObjective());
        value("Due date", old.getDueDate(), now.getDueDate());
        value("Publication date", old.getPublishDate(), now.getPublishDate());
        value("Publication time", old.getPublishTime(), now.getPublishTime());
        value("Effort", hours(old), hours(now));
        text("target audience", old.getTargetAudience(), now.getTargetAudience());
        text("core message", old.getCoreMessage(), now.getCoreMessage());
        text("audience problem", old.getAudienceProblem(), now.getAudienceProblem());
        text("content angle", old.getAngle(), now.getAngle());
        text("hook", old.getHook(), now.getHook());
        text("alternative hooks", old.getAlternativeHooks(), now.getAlternativeHooks());
        text("talking points", old.getTalkingPoints(), now.getTalkingPoints());
        text("outline", old.getOutline(), now.getOutline());
        text("script", old.getScript(), now.getScript());
        text("caption", old.getCaption(), now.getCaption());
        text("call to action", old.getCallToAction(), now.getCallToAction());
        text("notes", old.getNotes(), now.getNotes());
        items("content pillar", old.getPillars(), now.getPillars());
        items("topic", old.getTopics(), now.getTopics());
        items("campaign", old.getCampaigns(), now.getCampaigns());
        items("resource", old.getResources(), now.getResources());
        items("research", old.getResearch(), now.getResearch());
    }

    private static String hours(Idea idea) {
        return idea.getEffortHours() == null ? null : idea.getEffortHours() + " h";
    }

    /** Short values are shown in full: "Status: Inbox → Ready". */
    private void value(String name, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            lines.add(name + ": " + show(before) + " → " + show(after));
        }
    }

    /** Long text would fill the history, so only the fact that it changed is kept. */
    private void text(String name, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            lines.add("Edited " + name);
        }
    }

    private void items(String name, List<?> before, List<?> after) {
        for (Object item : after) {
            if (!before.contains(item)) {
                lines.add("Added " + name + " \"" + show(item) + "\"");
            }
        }
        for (Object item : before) {
            if (!after.contains(item)) {
                lines.add("Removed " + name + " \"" + show(item) + "\"");
            }
        }
    }

    private static String show(Object value) {
        if (value == null) {
            return "None";
        } else if (value instanceof Choice choice) {
            return choice.getLabel();
        } else if (value instanceof Label label) {
            return label.getName();
        } else if (value instanceof Attachment file) {
            return file.getFileName();
        } else if (value instanceof LocalTime time) {
            return TIME.format(time);
        } else if (value instanceof TemporalAccessor date) {
            return DATE.format(date);
        }
        return value.toString();
    }
}
