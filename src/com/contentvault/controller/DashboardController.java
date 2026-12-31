package com.contentvault.controller;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.model.Category;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaSort;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.LabelColor;
import com.contentvault.model.Platform;

/** Works out the numbers on the home screen and the dashboard from the current ideas. */
public class DashboardController extends Controller {

    /** The headline figures. Archived and trashed ideas are not counted, except where named. */
    public record Totals(int total, int newThisWeek, int inDevelopment, int ready, int inProduction, int published,
            int highPriority, int overdue, int archived, int openHours) {
    }

    /** One bar of a distribution. The key is what to filter by, or null for "none". */
    public record Share(Object key, String label, LabelColor color, int count) {
    }

    /** What happened in one week or month. */
    public record Period(String label, LocalDate start, int added, int published) {
    }

    DashboardController(AppContext app) {
        super(app);
    }

    public Totals getTotals(LocalDate today) {
        LocalDate week = IdeaFilter.startOfWeek(today);
        Map<IdeaStatus, Integer> byStatus = countByStatus();
        int total = 0;
        int newThisWeek = 0;
        int highPriority = 0;
        int overdue = 0;
        int openHours = 0;
        for (Idea idea : model().getActiveIdeas()) {
            total++;
            if (!idea.getCreatedAt().toLocalDate().isBefore(week)) {
                newThisWeek++;
            }
            if (idea.getPriority().isHigh() && idea.getStatus().isOpen()) {
                highPriority++;
            }
            if (idea.isOverdue(today)) {
                overdue++;
            }
            if (idea.getEffortHours() != null && idea.getStatus().isOpen()) {
                openHours += idea.getEffortHours();
            }
        }
        return new Totals(total, newThisWeek, byStatus.get(IdeaStatus.DEVELOPING), byStatus.get(IdeaStatus.READY),
                byStatus.get(IdeaStatus.IN_PRODUCTION), byStatus.get(IdeaStatus.PUBLISHED), highPriority, overdue,
                byStatus.get(IdeaStatus.ARCHIVED), openHours);
    }

    public Map<IdeaStatus, Integer> countByStatus() {
        Map<IdeaStatus, Integer> counts = new EnumMap<>(IdeaStatus.class);
        for (IdeaStatus status : IdeaStatus.values()) {
            counts.put(status, 0);
        }
        for (Idea idea : model().getExistingIdeas()) {
            counts.merge(idea.getStatus(), 1, Integer::sum);
        }
        return counts;
    }

    // Distributions

    public List<Share> getByPlatform() {
        List<Share> shares = new ArrayList<>();
        for (Platform platform : Platform.values()) {
            addShare(shares, platform, platform.getLabel(), null, idea -> idea.getPlatform() == platform);
        }
        addShare(shares, null, "No platform", null, idea -> idea.getPlatform() == null);
        return largestFirst(shares);
    }

    public List<Share> getByCategory() {
        List<Share> shares = new ArrayList<>();
        for (Category category : model().getCategories()) {
            addShare(shares, category, category.getName(), category.getColor(), idea -> idea.getCategory() == category);
        }
        addShare(shares, null, "No category", null, idea -> idea.getCategory() == null);
        return largestFirst(shares);
    }

    /** An idea can support several pillars, so these can add up to more than the total. */
    public List<Share> getByPillar() {
        List<Share> shares = new ArrayList<>();
        for (ContentPillar pillar : model().getPillars()) {
            addShare(shares, pillar, pillar.getName(), pillar.getColor(), idea -> idea.getPillars().contains(pillar));
        }
        addShare(shares, null, "No pillar", null, idea -> idea.getPillars().isEmpty());
        return largestFirst(shares);
    }

    private void addShare(List<Share> shares, Object key, String label, LabelColor color, java.util.function.Predicate<Idea> test) {
        int count = LinearSearch.findAll(model().getActiveIdeas(), test).size();
        if (count > 0) {
            shares.add(new Share(key, label, color, count));
        }
    }

    /** Biggest first, with "none" always last. */
    private static List<Share> largestFirst(List<Share> shares) {
        return MergeSort.sort(shares, Comparator.comparing((Share share) -> share.key() == null)
                .thenComparing(Comparator.comparingInt(Share::count).reversed()));
    }

    // Weeks and months

    /** Ideas added and published in each of the latest weeks, oldest first. */
    public List<Period> getWeeks(LocalDate today, int count) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
        List<Period> weeks = new ArrayList<>();
        LocalDate thisWeek = IdeaFilter.startOfWeek(today);
        for (int back = count - 1; back >= 0; back--) {
            LocalDate start = thisWeek.minusWeeks(back);
            weeks.add(countPeriod(format.format(start), start, start.plusDays(6)));
        }
        return weeks;
    }

    public List<Period> getMonths(LocalDate today, int count) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
        List<Period> months = new ArrayList<>();
        for (int back = count - 1; back >= 0; back--) {
            YearMonth month = YearMonth.from(today).minusMonths(back);
            months.add(countPeriod(format.format(month), month.atDay(1), month.atEndOfMonth()));
        }
        return months;
    }

    private Period countPeriod(String label, LocalDate from, LocalDate to) {
        int added = 0;
        int published = 0;
        for (Idea idea : model().getExistingIdeas()) {
            if (isBetween(idea.getCreatedAt().toLocalDate(), from, to)) {
                added++;
            }
            if (idea.getPublishedAt() != null && isBetween(idea.getPublishedAt().toLocalDate(), from, to)) {
                published++;
            }
        }
        return new Period(label, from, added, published);
    }

    private static boolean isBetween(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    // Short lists

    public List<Idea> getUpcoming(LocalDate today, int limit) {
        List<Idea> upcoming = LinearSearch.findAll(model().getActiveIdeas(),
                idea -> idea.getStatus().isOpen() && idea.getPublishDate() != null && !idea.getPublishDate().isBefore(today));
        return first(MergeSort.sort(upcoming, IdeaSort.PUBLISH_DATE.comparator(true)), limit);
    }

    public List<Idea> getRecentlyUpdated(int limit) {
        return first(MergeSort.sort(model().getActiveIdeas(), IdeaSort.UPDATED.comparator(false)), limit);
    }

    public List<Idea> getHighPriority(int limit) {
        List<Idea> urgent = LinearSearch.findAll(model().getActiveIdeas(), idea -> idea.getPriority().isHigh() && idea.getStatus().isOpen());
        return first(MergeSort.sort(MergeSort.sort(urgent, IdeaSort.DUE_DATE.comparator(true)), IdeaSort.PRIORITY.comparator(false)), limit);
    }

    private static List<Idea> first(List<Idea> ideas, int limit) {
        return ideas.subList(0, Math.min(limit, ideas.size()));
    }
}
