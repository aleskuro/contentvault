package com.contentvault.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.contentvault.model.Attachment;
import com.contentvault.model.CalendarEntry;
import com.contentvault.model.Campaign;
import com.contentvault.model.Choice;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.Label;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.Topic;
import com.contentvault.model.VaultItem;
import com.contentvault.model.VaultModel;
import com.contentvault.util.Csv;
import com.contentvault.util.Json;

/** Writes ideas, or the whole workspace, to files that other programs can read. */
public class ExportController extends Controller {

    ExportController(AppContext app) {
        super(app);
    }

    public void exportCsv(List<Idea> ideas, Path file) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        for (Idea idea : ideas) {
            Map<String, Object> values = describe(idea);
            if (rows.isEmpty()) {
                rows.add(new ArrayList<>(values.keySet()));
            }
            List<String> row = new ArrayList<>();
            for (Object value : values.values()) {
                row.add(value == null ? "" : value instanceof List<?> list ? String.join("; ", list.stream().map(String::valueOf).toList()) : value.toString());
            }
            rows.add(row);
        }
        Files.writeString(file, Csv.write(rows), StandardCharsets.UTF_8);
    }

    public void exportJson(List<Idea> ideas, Path file) throws IOException {
        Files.writeString(file, Json.write(ideas.stream().map(this::describe).toList()), StandardCharsets.UTF_8);
    }

    /** Writes everything except the trash and the contents of files. */
    public void exportWorkspace(Path file) throws IOException {
        VaultModel model = model();
        Map<String, Object> all = new LinkedHashMap<>();
        all.put("workspace", model.getWorkspace().getName());
        all.put("exportedAt", LocalDateTime.now());
        all.put("ideas", model.getExistingIdeas().stream().map(this::describe).toList());
        all.put("resources", VaultModel.withoutTrashed(model.getResources()).stream().map(this::describe).toList());
        all.put("research", VaultModel.withoutTrashed(model.getResearch()).stream().map(this::describe).toList());
        all.put("categories", describeLabels(model.getCategories()));
        all.put("tags", describeLabels(model.getTags()));
        all.put("contentPillars", describeLabels(model.getPillars()));
        all.put("topics", describeLabels(model.getTopics()));
        all.put("collections", describeLabels(model.getCollections()));
        all.put("campaigns", describeLabels(model.getCampaigns()));
        all.put("calendar", model.getEntries().stream().map(ExportController::describe).toList());
        Files.writeString(file, Json.write(all), StandardCharsets.UTF_8);
    }

    private Map<String, Object> describe(Idea idea) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("ID", idea.getKey());
        values.put("Title", idea.getTitle());
        values.put("Description", idea.getDescription());
        values.put("Status", label(idea.getStatus()));
        values.put("Priority", label(idea.getPriority()));
        values.put("Category", idea.getCategory() == null ? null : idea.getCategory().getName());
        values.put("Tags", names(idea.getTags()));
        values.put("Content pillars", names(idea.getPillars()));
        values.put("Topics", names(idea.getTopics().stream().filter(topic -> !topic.isSubtopic()).toList()));
        values.put("Subtopics", names(idea.getTopics().stream().filter(Topic::isSubtopic).toList()));
        values.put("Collections", names(model().getCollectionsOf(idea)));
        values.put("Campaigns", names(idea.getCampaigns()));
        values.put("Platform", label(idea.getPlatform()));
        values.put("Format", label(idea.getFormat()));
        values.put("Objective", label(idea.getObjective()));
        values.put("Target audience", idea.getTargetAudience());
        values.put("Core message", idea.getCoreMessage());
        values.put("Audience problem", idea.getAudienceProblem());
        values.put("Content angle", idea.getAngle());
        values.put("Hook", idea.getHook());
        values.put("Alternative hooks", idea.getAlternativeHooks());
        values.put("Talking points", idea.getTalkingPoints());
        values.put("Outline", idea.getOutline());
        values.put("Script", idea.getScript());
        values.put("Caption", idea.getCaption());
        values.put("Call to action", idea.getCallToAction());
        values.put("Notes", idea.getNotes());
        values.put("Effort (hours)", idea.getEffortHours());
        values.put("Due date", idea.getDueDate());
        values.put("Publication date", idea.getPublishDate());
        values.put("Publication time", idea.getPublishTime());
        values.put("Published at", idea.getPublishedAt());
        values.put("Related ideas", titles(model().getRelatedIdeas(idea)));
        values.put("Research", titles(VaultModel.withoutTrashed(idea.getResearch())));
        values.put("Resources", titles(VaultModel.withoutTrashed(idea.getResources())));
        values.put("Added", idea.getCreatedAt());
        values.put("Updated", idea.getUpdatedAt());
        return values;
    }

    private Map<String, Object> describe(Resource resource) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("title", resource.getTitle());
        values.put("type", label(resource.getType()));
        values.put("description", resource.getDescription());
        values.put("content", resource.getBody());
        values.put("url", resource.getUrl());
        values.put("file", resource.getFile() == null ? null : resource.getFile().getFileName());
        values.put("tags", names(resource.getTags()));
        values.put("ideas", titles(model().getIdeasUsing(resource)));
        values.put("archived", resource.isArchived());
        values.put("added", resource.getCreatedAt());
        return values;
    }

    private Map<String, Object> describe(ResearchRecord record) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("title", record.getTitle());
        values.put("type", label(record.getType()));
        values.put("url", record.getUrl());
        values.put("source", record.getSource());
        values.put("publishedOn", record.getPublishedOn());
        values.put("description", record.getDescription());
        values.put("keyFindings", record.getKeyFindings());
        values.put("notes", record.getNotes());
        values.put("files", record.getAttachments().stream().map(Attachment::getFileName).toList());
        values.put("tags", names(record.getTags()));
        values.put("ideas", titles(model().getIdeasUsing(record)));
        values.put("archived", record.isArchived());
        values.put("added", record.getCreatedAt());
        return values;
    }

    private static Map<String, Object> describe(CalendarEntry entry) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("title", entry.getTitle());
        values.put("type", label(entry.getType()));
        values.put("date", entry.getDate());
        values.put("time", entry.getTime());
        values.put("platform", label(entry.getPlatform()));
        values.put("notes", entry.getNotes());
        values.put("completed", entry.isCompleted());
        values.put("idea", entry.getIdea() == null ? null : entry.getIdea().getTitle());
        return values;
    }

    private static List<Map<String, Object>> describeLabels(List<? extends Label> labels) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Label item : labels) {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("name", item.getName());
            values.put("description", item.getDescription());
            values.put("color", label(item.getColor()));
            if (item instanceof Topic topic) {
                values.put("parent", topic.getParent() == null ? null : topic.getParent().getName());
            } else if (item instanceof ContentCollection collection) {
                values.put("ideas", titles(VaultModel.withoutTrashed(collection.getIdeas())));
                values.put("resources", titles(VaultModel.withoutTrashed(collection.getResources())));
            } else if (item instanceof Campaign campaign) {
                values.put("goal", campaign.getGoal());
                values.put("status", label(campaign.getStatus()));
                values.put("startDate", campaign.getStartDate());
                values.put("endDate", campaign.getEndDate());
            }
            list.add(values);
        }
        return list;
    }

    private static String label(Choice choice) {
        return choice == null ? null : choice.getLabel();
    }

    private static List<String> names(List<? extends Label> labels) {
        return labels.stream().map(Label::getName).toList();
    }

    private static List<String> titles(List<? extends VaultItem> items) {
        return items.stream().map(VaultItem::getTitle).toList();
    }
}
