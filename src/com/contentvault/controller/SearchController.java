package com.contentvault.controller;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.contentvault.algorithm.BinarySearch;
import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.model.Campaign;
import com.contentvault.model.Choice;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaDate;
import com.contentvault.model.Label;
import com.contentvault.model.SearchField;
import com.contentvault.model.VaultItem;
import com.contentvault.util.InputParser;
import com.contentvault.util.ValidationException;

/** Searches the whole workspace. Uses binary search where the data can be sorted for it, and linear search otherwise. */
public class SearchController extends Controller {

    /** What to look in. */
    public enum Mode implements Choice {
        EVERYTHING("Everything"),
        TITLE_STARTS("Title starts with"),
        TITLE_CONTAINS("Title contains"),
        DESCRIPTION("Description contains"),
        DATE_ADDED("Date added"),
        DUE_DATE("Due date"),
        PUBLICATION_DATE("Publication date");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String getLabel() { return label; }

        public boolean isDate() { return dateKind() != null; }

        IdeaDate dateKind() {
            return switch (this) {
                case DATE_ADDED -> IdeaDate.ADDED;
                case DUE_DATE -> IdeaDate.DUE;
                case PUBLICATION_DATE -> IdeaDate.PUBLICATION;
                default -> null;
            };
        }
    }

    /** Kinds of record a result can be. */
    public enum Kind implements Choice {
        IDEA("Ideas"), RESEARCH("Research"), RESOURCE("Resources"), COLLECTION("Collections"),
        CAMPAIGN("Campaigns"), CATEGORY("Categories"), PILLAR("Pillars"), TAG("Tags");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        @Override
        public String getLabel() { return label; }
    }

    /**
     * One match.
     *
     * @param record the matching {@link VaultItem} or {@link Label}
     * @param field  where it matched, or null when it was the title
     * @param excerpt text around the match, or an empty string
     */
    public record Result(Kind kind, Object record, String title, String field, String excerpt, LocalDateTime updatedAt) {
    }

    /** The matches and how they were found. */
    public record Report(List<Result> results, String method, int checked, long nanoseconds) {
    }

    /** Everything that makes up one search. An empty set of kinds means all of them. */
    public record Query(String text, Mode mode, Set<Kind> kinds, boolean withArchived) {

        /** One line of text, for saved searches. */
        public String toText() {
            return "mode=" + mode + "&kinds=" + kinds.stream().map(Kind::name).collect(Collectors.joining(","))
                    + "&archived=" + withArchived + "&text=" + URLEncoder.encode(text.trim(), StandardCharsets.UTF_8);
        }

        /** Reads what {@link #toText()} wrote. Parts that are missing or unknown keep their normal value. */
        public static Query fromText(String saved) {
            Map<String, String> parts = new HashMap<>();
            for (String part : saved.split("&")) {
                String[] pair = part.split("=", 2);
                parts.put(pair[0], pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "");
            }
            Set<Kind> kinds = EnumSet.noneOf(Kind.class);
            for (Kind kind : Kind.values()) {
                if (List.of(parts.getOrDefault("kinds", "").split(",")).contains(kind.name())) {
                    kinds.add(kind);
                }
            }
            Mode mode = Mode.EVERYTHING;
            for (Mode option : Mode.values()) {
                if (option.name().equals(parts.get("mode"))) {
                    mode = option;
                }
            }
            return new Query(parts.getOrDefault("text", ""), mode, kinds, Boolean.parseBoolean(parts.get("archived")));
        }
    }

    SearchController(AppContext app) {
        super(app);
    }

    public Report search(Query query) {
        return search(query.text(), query.mode(), query.kinds(), query.withArchived());
    }

    /** Runs a search. An empty set of kinds means all of them. */
    public Report search(String text, Mode mode, Set<Kind> kinds, boolean withArchived) {
        String query = text.trim();
        if (query.isEmpty()) {
            return new Report(List.of(), "", 0, 0);
        }
        long start = System.nanoTime();
        List<Result> results = new ArrayList<>();
        String method;
        int checked;
        if (mode == Mode.TITLE_STARTS) {
            List<Idea> sorted = model().getIdeasByTitle();
            for (Idea idea : findByTitleStart(query)) {
                results.add(result(idea, null, idea.getDescription()));
            }
            method = "binary search";
            checked = binarySteps(sorted.size());
        } else if (mode.isDate()) {
            LocalDate date = InputParser.parseDate(query);
            for (Idea idea : findByDate(mode.dateKind(), date)) {
                results.add(result(idea, null, idea.getDescription()));
            }
            method = "binary search";
            checked = binarySteps(model().getIdeasByDate(mode.dateKind()).size());
        } else {
            results = searchLinearly(query.toLowerCase(), mode);
            method = "linear search";
            checked = LinearSearch.findAll(model().getAllItems(), item -> !item.isTrashed()).size() + allLabels().size();
        }
        results = LinearSearch.findAll(results, result -> (kinds.isEmpty() || kinds.contains(result.kind()))
                && (withArchived || !(result.record() instanceof VaultItem item) || !item.isArchived()));
        return new Report(results, method, checked, System.nanoTime() - start);
    }

    /** The most records binary search has to look at: two searches of log2(n) steps each. */
    private static int binarySteps(int size) {
        return size == 0 ? 0 : 2 * (32 - Integer.numberOfLeadingZeros(size));
    }

    /** Ideas whose title begins with the text. Uses binary search on titles in alphabetical order. */
    public List<Idea> findByTitleStart(String text) {
        String start = text.trim().toLowerCase();
        return BinarySearch.findAll(model().getIdeasByTitle(), idea -> {
            String title = idea.getTitle().toLowerCase();
            return title.startsWith(start) ? 0 : title.compareTo(start);
        });
    }

    /** Ideas with exactly this date. Uses binary search on ideas in date order. */
    public List<Idea> findByDate(IdeaDate kind, LocalDate date) {
        if (date == null) {
            throw new ValidationException("date", "Enter the date as year-month-day, like 2027-03-15");
        }
        return BinarySearch.findAll(model().getIdeasByDate(kind), idea -> kind.of(idea).compareTo(date));
    }

    /** Checks every record for all of the words, in any order. Title matches come first. */
    private List<Result> searchLinearly(String query, Mode mode) {
        String[] words = query.split("\\s+");
        List<Result> results = new ArrayList<>();
        for (VaultItem item : model().getAllItems()) {
            Result match = item.isTrashed() ? null : match(item, words, mode);
            if (match != null) {
                results.add(match);
            }
        }
        if (mode != Mode.DESCRIPTION) {
            for (Label label : allLabels()) {
                String extra = label instanceof Campaign campaign ? campaign.getGoal() : "";
                String content = mode == Mode.EVERYTHING ? label.getName() + "\n" + label.getDescription() + "\n" + extra : label.getName();
                if (containsAll(content, words)) {
                    results.add(new Result(kindOf(label), label, label.getName(), null, label.getDescription(), label.getUpdatedAt()));
                }
            }
        }
        Comparator<Result> order = Comparator.comparingInt((Result result) -> rank(result, query))
                .thenComparing(Comparator.comparing(Result::updatedAt).reversed());
        return MergeSort.sort(results, order);
    }

    private static int rank(Result result, String query) {
        String title = result.title().toLowerCase();
        return title.startsWith(query) ? 0 : title.contains(query) ? 1 : result.field() == null ? 2 : 3;
    }

    private static Result match(VaultItem item, String[] words, Mode mode) {
        if (mode == Mode.TITLE_CONTAINS) {
            return containsAll(item.getTitle(), words) ? result(item, null, item.getDescription()) : null;
        }
        if (mode == Mode.DESCRIPTION) {
            return containsAll(item.getDescription(), words) ? result(item, "Description", excerpt(item.getDescription(), words)) : null;
        }
        StringBuilder all = new StringBuilder(item.getTitle());
        for (SearchField field : item.getSearchFields()) {
            all.append('\n').append(field.text());
        }
        if (!containsAll(all.toString(), words)) {
            return null;
        }
        if (containsAll(item.getTitle(), words)) {
            return result(item, null, item.getDescription());
        }
        for (SearchField field : item.getSearchFields()) {
            if (containsAny(field.text(), words)) {
                return result(item, field.name(), excerpt(field.text(), words));
            }
        }
        return result(item, null, item.getDescription());
    }

    private static Result result(VaultItem item, String field, String excerpt) {
        return new Result(Kind.valueOf(item.getKind().name()), item, item.getTitle(), field, excerpt, item.getUpdatedAt());
    }

    private List<Label> allLabels() {
        List<Label> labels = new ArrayList<>(model().getCollections());
        labels.addAll(model().getCampaigns());
        labels.addAll(model().getCategories());
        labels.addAll(model().getPillars());
        labels.addAll(model().getTags());
        return labels;
    }

    private static Kind kindOf(Label label) {
        return switch (label.getKindName()) {
            case "collection" -> Kind.COLLECTION;
            case "campaign" -> Kind.CAMPAIGN;
            case "category" -> Kind.CATEGORY;
            case "content pillar" -> Kind.PILLAR;
            default -> Kind.TAG;
        };
    }

    private static boolean containsAll(String text, String[] words) {
        String content = text.toLowerCase();
        for (String word : words) {
            if (!content.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private static boolean containsAny(String text, String[] words) {
        return firstMatch(text, words) >= 0;
    }

    private static int firstMatch(String text, String[] words) {
        String content = text.toLowerCase();
        int first = -1;
        for (String word : words) {
            int at = content.indexOf(word);
            if (at >= 0 && (first < 0 || at < first)) {
                first = at;
            }
        }
        return first;
    }

    /** About 140 characters around the first match, on one line. */
    static String excerpt(String text, String[] words) {
        int at = Math.max(0, firstMatch(text, words));
        int start = Math.max(0, at - 40);
        if (start > 0) {
            int space = text.indexOf(' ', start);
            start = space >= 0 && space < at ? space + 1 : start;
        }
        int end = Math.min(text.length(), start + 140);
        String part = text.substring(start, end).replaceAll("\\s+", " ").trim();
        return (start > 0 ? "…" : "") + part + (end < text.length() ? "…" : "");
    }
}
