package com.contentvault.model;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * The filters above a list of ideas. Values inside one group are alternatives
 * (Ready or Backlog), and the groups are combined (Ready and YouTube).
 */
public class IdeaFilter {

    /** Quick date filters. */
    public enum When implements Choice {
        ANY("Any date"),
        OVERDUE("Overdue"),
        DUE_SOON("Due in 7 days"),
        SCHEDULED("Has a publication date"),
        UNSCHEDULED("No publication date"),
        ADDED_THIS_WEEK("Added this week");

        private final String label;

        When(String label) {
            this.label = label;
        }

        @Override
        public String getLabel() { return label; }
    }

    private String text = "";
    private When when = When.ANY;
    private final Set<IdeaStatus> statuses = EnumSet.noneOf(IdeaStatus.class);
    private final Set<Priority> priorities = EnumSet.noneOf(Priority.class);
    private final Set<Platform> platforms = EnumSet.noneOf(Platform.class);
    private final Set<ContentFormat> formats = EnumSet.noneOf(ContentFormat.class);
    private final Set<Category> categories = new LinkedHashSet<>();
    private final Set<ContentPillar> pillars = new LinkedHashSet<>();
    private final Set<Tag> tags = new LinkedHashSet<>();
    private final Set<Topic> topics = new LinkedHashSet<>();
    private final Set<Campaign> campaigns = new LinkedHashSet<>();
    private final Set<ContentCollection> collections = new LinkedHashSet<>();

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public When getWhen() { return when; }
    public void setWhen(When when) { this.when = when; }
    public Set<IdeaStatus> getStatuses() { return statuses; }
    public Set<Priority> getPriorities() { return priorities; }
    public Set<Platform> getPlatforms() { return platforms; }
    public Set<ContentFormat> getFormats() { return formats; }
    public Set<Category> getCategories() { return categories; }
    public Set<ContentPillar> getPillars() { return pillars; }
    public Set<Tag> getTags() { return tags; }
    public Set<Topic> getTopics() { return topics; }
    public Set<Campaign> getCampaigns() { return campaigns; }
    public Set<ContentCollection> getCollections() { return collections; }

    private List<Set<?>> groups() {
        return List.of(statuses, priorities, platforms, formats, categories, pillars, tags, topics, campaigns, collections);
    }

    /** How many filters are on, not counting the search text. */
    public int getActiveCount() {
        int count = when == When.ANY ? 0 : 1;
        for (Set<?> group : groups()) {
            count += group.size();
        }
        return count;
    }

    public void clear() {
        text = "";
        when = When.ANY;
        for (Set<?> group : groups()) {
            group.clear();
        }
    }

    /** True when an idea passes every filter. Archived ideas only show when asked for. */
    public boolean matches(Idea idea) {
        if (idea.isTrashed()) {
            return false;
        }
        boolean statusFits = statuses.isEmpty() ? !idea.isArchived() : statuses.contains(idea.getStatus());
        return statusFits && matchesExceptStatus(idea);
    }

    /** Same check without the status, for the board, where every status has its own column. */
    public boolean matchesExceptStatus(Idea idea) {
        return (priorities.isEmpty() || priorities.contains(idea.getPriority()))
                && (platforms.isEmpty() || platforms.contains(idea.getPlatform()))
                && (formats.isEmpty() || formats.contains(idea.getFormat()))
                && (categories.isEmpty() || categories.contains(idea.getCategory()))
                && sharesAny(pillars, idea.getPillars())
                && sharesAny(tags, idea.getTags())
                && sharesAny(topics, idea.getTopics())
                && sharesAny(campaigns, idea.getCampaigns())
                && (collections.isEmpty() || collections.stream().anyMatch(collection -> collection.getIdeas().contains(idea)))
                && matchesDate(idea, LocalDate.now())
                && matchesText(idea);
    }

    private static boolean sharesAny(Set<?> wanted, List<?> actual) {
        if (wanted.isEmpty()) {
            return true;
        }
        for (Object value : actual) {
            if (wanted.contains(value)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesDate(Idea idea, LocalDate today) {
        return switch (when) {
            case ANY -> true;
            case OVERDUE -> idea.isOverdue(today);
            case DUE_SOON -> idea.getDueDate() != null && idea.getStatus().isOpen()
                    && !idea.getDueDate().isBefore(today) && !idea.getDueDate().isAfter(today.plusDays(7));
            case SCHEDULED -> idea.getPublishDate() != null;
            case UNSCHEDULED -> idea.getPublishDate() == null;
            case ADDED_THIS_WEEK -> !idea.getCreatedAt().toLocalDate().isBefore(startOfWeek(today));
        };
    }

    public static LocalDate startOfWeek(LocalDate day) {
        return day.minusDays(day.getDayOfWeek().getValue() - 1L);
    }

    /** Every word has to appear somewhere, in any order. */
    private boolean matchesText(Idea idea) {
        if (text.isBlank()) {
            return true;
        }
        StringBuilder all = new StringBuilder(idea.getTitle());
        for (SearchField field : idea.getSearchFields()) {
            all.append('\n').append(field.text());
        }
        String content = all.toString().toLowerCase();
        for (String word : text.trim().toLowerCase().split("\\s+")) {
            if (!content.contains(word)) {
                return false;
            }
        }
        return true;
    }

    // Saving and loading

    /** Writes the filters as text, such as "status=READY,BACKLOG&tag=4". */
    public String toQuery() {
        List<String> parts = new ArrayList<>();
        if (!text.isBlank()) {
            parts.add("text=" + URLEncoder.encode(text.trim(), StandardCharsets.UTF_8));
        }
        if (when != When.ANY) {
            parts.add("when=" + when.name());
        }
        addPart(parts, "status", statuses, Enum::name);
        addPart(parts, "priority", priorities, Enum::name);
        addPart(parts, "platform", platforms, Enum::name);
        addPart(parts, "format", formats, Enum::name);
        addPart(parts, "category", categories, IdeaFilter::idText);
        addPart(parts, "pillar", pillars, IdeaFilter::idText);
        addPart(parts, "tag", tags, IdeaFilter::idText);
        addPart(parts, "topic", topics, IdeaFilter::idText);
        addPart(parts, "campaign", campaigns, IdeaFilter::idText);
        addPart(parts, "collection", collections, IdeaFilter::idText);
        return String.join("&", parts);
    }

    private static String idText(BaseEntity entity) {
        return String.valueOf(entity.getId());
    }

    private static <T> void addPart(List<String> parts, String name, Collection<T> values, Function<T, String> toText) {
        if (!values.isEmpty()) {
            parts.add(name + "=" + String.join(",", values.stream().map(toText).toList()));
        }
    }

    /** Reads filters back. Labels that were deleted since are skipped. */
    public static IdeaFilter fromQuery(String query, VaultModel model) {
        IdeaFilter filter = new IdeaFilter();
        for (String part : query.split("&")) {
            int equals = part.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String value = part.substring(equals + 1);
            String[] values = value.split(",");
            switch (part.substring(0, equals)) {
                case "text" -> filter.text = URLDecoder.decode(value, StandardCharsets.UTF_8);
                case "when" -> filter.when = When.valueOf(value);
                case "status" -> readChoices(values, IdeaStatus.class, filter.statuses);
                case "priority" -> readChoices(values, Priority.class, filter.priorities);
                case "platform" -> readChoices(values, Platform.class, filter.platforms);
                case "format" -> readChoices(values, ContentFormat.class, filter.formats);
                case "category" -> readLabels(values, model.getCategories(), filter.categories);
                case "pillar" -> readLabels(values, model.getPillars(), filter.pillars);
                case "tag" -> readLabels(values, model.getTags(), filter.tags);
                case "topic" -> readLabels(values, model.getTopics(), filter.topics);
                case "campaign" -> readLabels(values, model.getCampaigns(), filter.campaigns);
                case "collection" -> readLabels(values, model.getCollections(), filter.collections);
                default -> { } // Written by a newer version. Safe to ignore.
            }
        }
        return filter;
    }

    private static <E extends Enum<E>> void readChoices(String[] names, Class<E> type, Set<E> target) {
        for (String name : names) {
            target.add(Enum.valueOf(type, name));
        }
    }

    private static <T extends Label> void readLabels(String[] ids, List<T> available, Set<T> target) {
        for (T label : available) {
            for (String id : ids) {
                if (id.equals(idText(label))) {
                    target.add(label);
                }
            }
        }
    }
}
