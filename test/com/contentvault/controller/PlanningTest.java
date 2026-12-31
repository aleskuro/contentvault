package com.contentvault.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.Test;

import com.contentvault.controller.CalendarController.CalendarItem;
import com.contentvault.controller.SearchController.Kind;
import com.contentvault.controller.SearchController.Mode;
import com.contentvault.model.CalendarEntry;
import com.contentvault.model.Category;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaDate;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaSort;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.SavedView;
import com.contentvault.model.Tag;

/** Filters, search, dashboard, calendar and export. */
public class PlanningTest extends VaultTestBase {

    private static final LocalDate TODAY = LocalDate.now();

    private List<String> titles(List<Idea> ideas) {
        return ideas.stream().map(Idea::getTitle).toList();
    }

    private List<String> find(IdeaFilter filter, IdeaSort sort, boolean ascending) {
        return titles(app.ideas().find(filter, sort, ascending));
    }

    // Filters and sorting

    @Test
    public void filtersCombine() {
        Tag draft = new Tag();
        draft.setName("camera");
        Tag tag = app.organization().add(draft);
        idea("A", i -> { i.setPlatform(Platform.YOUTUBE); i.setPriority(Priority.HIGH); i.setTags(List.of(tag)); });
        idea("B", i -> { i.setPlatform(Platform.YOUTUBE); i.setPriority(Priority.LOW); });
        idea("C", i -> { i.setPlatform(Platform.TIKTOK); i.setPriority(Priority.HIGH); });
        Idea archived = idea("D");
        app.trash().archive(List.of(archived));
        IdeaFilter filter = new IdeaFilter();
        assertEquals("Archived ideas are hidden", List.of("A", "B", "C"), find(filter, IdeaSort.TITLE, true));
        filter.getPlatforms().add(Platform.YOUTUBE);
        assertEquals(List.of("B", "A"), find(filter, IdeaSort.TITLE, false));
        filter.getPlatforms().add(Platform.TIKTOK);
        filter.getPriorities().add(Priority.HIGH);
        assertEquals(List.of("A", "C"), find(filter, IdeaSort.TITLE, true));
        filter.getTags().add(tag);
        assertEquals(List.of("A"), find(filter, IdeaSort.TITLE, true));
        assertEquals(4, filter.getActiveCount());
        IdeaFilter copy = IdeaFilter.fromQuery(filter.toQuery(), model());
        assertEquals(filter.toQuery(), copy.toQuery());
        filter.clear();
        filter.getStatuses().add(IdeaStatus.ARCHIVED);
        assertEquals(List.of("D"), find(filter, IdeaSort.TITLE, true));
    }

    @Test
    public void textFilterFindsWordsInAnyOrder() {
        idea("Studio lights", i -> i.setNotes("Cheap softbox & ring light"));
        idea("Audio basics");
        IdeaFilter filter = new IdeaFilter();
        filter.setText("softbox studio");
        assertEquals(List.of("Studio lights"), find(filter, IdeaSort.TITLE, true));
        filter.setText("cv-2");
        assertEquals(List.of("Audio basics"), find(filter, IdeaSort.TITLE, true));
        filter.setText("50% & more=yes, ok");
        assertEquals("50% & more=yes, ok", IdeaFilter.fromQuery(filter.toQuery(), model()).getText());
    }

    @Test
    public void sortingPutsMissingValuesLastBothWays() {
        idea("None");
        idea("Late", i -> { i.setDueDate(TODAY.plusDays(9)); i.setEffortHours(1); });
        idea("Soon", i -> { i.setDueDate(TODAY.plusDays(1)); i.setEffortHours(8); });
        IdeaFilter all = new IdeaFilter();
        assertEquals(List.of("Soon", "Late", "None"), find(all, IdeaSort.DUE_DATE, true));
        assertEquals(List.of("Late", "Soon", "None"), find(all, IdeaSort.DUE_DATE, false));
        assertEquals(List.of("Late", "Soon", "None"), find(all, IdeaSort.EFFORT, true));
        assertEquals(List.of("Soon", "Late", "None"), find(all, IdeaSort.EFFORT, false));
    }

    @Test
    public void dateFiltersWork() {
        idea("Overdue", i -> i.setDueDate(TODAY.minusDays(1)));
        idea("Soon", i -> { i.setDueDate(TODAY.plusDays(3)); i.setPublishDate(TODAY.plusDays(20)); });
        IdeaFilter filter = new IdeaFilter();
        filter.setWhen(IdeaFilter.When.OVERDUE);
        assertEquals(List.of("Overdue"), find(filter, IdeaSort.TITLE, true));
        filter.setWhen(IdeaFilter.When.DUE_SOON);
        assertEquals(List.of("Soon"), find(filter, IdeaSort.TITLE, true));
        filter.setWhen(IdeaFilter.When.UNSCHEDULED);
        assertEquals(List.of("Overdue"), find(filter, IdeaSort.TITLE, true));
    }

    @Test
    public void savedViewsAreRestored() {
        IdeaFilter filter = new IdeaFilter();
        filter.getStatuses().add(IdeaStatus.READY);
        app.ideas().saveView(SavedView.Scope.IDEAS, "Ready to go", filter.toQuery());
        assertRejected("name", "already have", () -> app.ideas().saveView(SavedView.Scope.IDEAS, "READY to go", ""));
        app.ideas().saveView(SavedView.Scope.SEARCH, "Ready to go", "text=x");
        restart();
        assertEquals(2, model().getSavedViews().size());
        SavedView view = model().getSavedViews().get(0);
        app.ideas().deleteView(view);
        restart();
        assertEquals(1, model().getSavedViews().size());
    }

    // Search

    private SearchController.Report search(String text, Mode mode) {
        return app.search().search(text, mode, Set.of(), true);
    }

    @Test
    public void titleSearchUsesBinarySearch() {
        for (int i = 0; i < 100; i++) {
            idea("Idea " + (char) ('a' + i % 26) + " " + i);
        }
        idea("Zebra crossing");
        idea("zebra stripes");
        SearchController.Report report = search("ZEB", Mode.TITLE_STARTS);
        assertEquals("binary search", report.method());
        assertEquals(2, report.results().size());
        assertTrue("Checked " + report.checked(), report.checked() < 20);
        assertTrue(search("crossing", Mode.TITLE_STARTS).results().isEmpty());
        assertEquals(1, search("crossing", Mode.TITLE_CONTAINS).results().size());
        assertEquals("linear search", search("crossing", Mode.TITLE_CONTAINS).method());
    }

    @Test
    public void dateSearchFindsTheWholeDay() {
        idea("A", i -> i.setPublishDate(LocalDate.of(2027, 1, 5)));
        idea("B", i -> i.setPublishDate(LocalDate.of(2027, 1, 5)));
        idea("C", i -> i.setPublishDate(LocalDate.of(2027, 1, 6)));
        assertEquals(2, search("2027-01-05", Mode.PUBLICATION_DATE).results().size());
        assertEquals(3, search(TODAY.toString(), Mode.DATE_ADDED).results().size());
        assertEquals(0, app.search().findByDate(IdeaDate.DUE, TODAY).size());
        assertRejected("date", "must be a number", () -> search("year-01-05", Mode.PUBLICATION_DATE));
    }

    @Test
    public void searchCoversTheWholeWorkspace() {
        idea("Plain title", i -> i.setScript("Somewhere in here is the word Aurora, near the end"));
        ResearchRecord record = new ResearchRecord();
        record.setTitle("Aurora study");
        record.setNotes("Colours");
        app.research().create(record);
        Category category = new Category();
        category.setName("Aurora");
        app.organization().add(category);
        Idea trashed = idea("Aurora in the trash");
        app.trash().moveToTrash(List.of(trashed));
        var results = search("aurora", Mode.EVERYTHING).results();
        assertEquals(3, results.size());
        assertEquals("Titles come before text", Kind.IDEA, results.get(2).kind());
        assertEquals("Script", results.get(2).field());
        assertTrue(results.get(2).excerpt().contains("Aurora"));
        assertEquals(1, app.search().search("aurora", Mode.EVERYTHING, Set.of(Kind.RESEARCH), true).results().size());
        assertTrue(search("", Mode.EVERYTHING).results().isEmpty());
        assertEquals("Words may be in different fields", 1, search("colours study", Mode.EVERYTHING).results().size());
    }

    @Test
    public void searchSeesChangesAtOnce() {
        Idea idea = idea("Before");
        assertEquals(1, search("bef", Mode.TITLE_STARTS).results().size());
        app.ideas().update(idea, i -> i.setTitle("After"));
        assertEquals(0, search("bef", Mode.TITLE_STARTS).results().size());
        assertEquals(1, search("aft", Mode.TITLE_STARTS).results().size());
    }

    // Dashboard

    @Test
    public void totalsMatchTheRecords() {
        idea("New", i -> { i.setPriority(Priority.URGENT); i.setEffortHours(3); i.setDueDate(TODAY.minusDays(2)); });
        Idea old = idea("Old", i -> i.setEffortHours(5));
        old.setCreatedAt(LocalDateTime.now().minusDays(30));
        idea("Building", i -> i.setStatus(IdeaStatus.DEVELOPING));
        Idea done = idea("Done", i -> { i.setPriority(Priority.HIGH); i.setEffortHours(100); });
        app.ideas().update(done, i -> i.changeStatus(IdeaStatus.PUBLISHED));
        app.trash().archive(List.of(idea("Archived")));
        app.trash().moveToTrash(List.of(idea("Trashed")));
        DashboardController.Totals totals = app.dashboard().getTotals(TODAY);
        assertEquals(new DashboardController.Totals(4, 3, 1, 0, 0, 1, 1, 1, 1, 8), totals);
        assertEquals(Integer.valueOf(2), app.dashboard().countByStatus().get(IdeaStatus.INBOX));
    }

    @Test
    public void distributionsAddUp() {
        Category draft = new Category();
        draft.setName("Tutorials");
        Category category = app.organization().add(draft);
        idea("A", i -> { i.setPlatform(Platform.YOUTUBE); i.setCategory(category); });
        idea("B", i -> i.setPlatform(Platform.YOUTUBE));
        idea("C", i -> i.setPlatform(Platform.X));
        idea("D");
        var platforms = app.dashboard().getByPlatform();
        assertEquals(List.of("YouTube", "X", "No platform"), platforms.stream().map(DashboardController.Share::label).toList());
        assertEquals(4, platforms.stream().mapToInt(DashboardController.Share::count).sum());
        assertEquals(List.of(1, 3), app.dashboard().getByCategory().stream().map(DashboardController.Share::count).toList());
        assertEquals(1, app.dashboard().getByPillar().size());
    }

    @Test
    public void weeksAndMonthsAreCounted() {
        Idea lastWeek = idea("Last week");
        lastWeek.setCreatedAt(LocalDateTime.now().minusWeeks(1));
        Idea published = idea("Published");
        app.ideas().update(published, i -> i.changeStatus(IdeaStatus.PUBLISHED));
        var weeks = app.dashboard().getWeeks(TODAY, 8);
        assertEquals(8, weeks.size());
        assertEquals(1, weeks.get(6).added());
        assertEquals(1, weeks.get(7).added());
        assertEquals(1, weeks.get(7).published());
        var months = app.dashboard().getMonths(TODAY, 6);
        assertEquals(6, months.size());
        assertEquals(2, months.stream().mapToInt(DashboardController.Period::added).sum());
    }

    @Test
    public void shortListsAreInTheRightOrder() {
        idea("Tomorrow", i -> { i.setPublishDate(TODAY.plusDays(1)); i.setPriority(Priority.HIGH); });
        idea("Today", i -> { i.setPublishDate(TODAY); i.setPriority(Priority.URGENT); });
        idea("Yesterday", i -> i.setPublishDate(TODAY.minusDays(1)));
        assertEquals(List.of("Today", "Tomorrow"), titles(app.dashboard().getUpcoming(TODAY, 5)));
        assertEquals(List.of("Today", "Tomorrow"), titles(app.dashboard().getHighPriority(5)));
        assertEquals(1, app.dashboard().getRecentlyUpdated(1).size());
    }

    // Calendar

    @Test
    public void ideasAreScheduledAndMoved() {
        Idea idea = idea("Video", i -> i.setDueDate(TODAY.plusDays(2)));
        app.calendar().schedule(idea, TODAY.plusDays(3), LocalTime.of(18, 0));
        IdeaFilter none = new IdeaFilter();
        List<CalendarItem> items = app.calendar().getItems(TODAY, TODAY.plusDays(10), none, true);
        assertEquals(List.of(CalendarItem.Kind.DEADLINE, CalendarItem.Kind.PUBLICATION), items.stream().map(CalendarItem::kind).toList());
        app.calendar().moveTo(items.get(1), TODAY.plusDays(5));
        app.calendar().moveTo(items.get(0), TODAY.plusDays(4));
        restart();
        assertEquals(TODAY.plusDays(5), reloaded(idea).getPublishDate());
        assertEquals("The time is kept", LocalTime.of(18, 0), reloaded(idea).getPublishTime());
        assertEquals(TODAY.plusDays(4), reloaded(idea).getDueDate());
        app.calendar().schedule(reloaded(idea), null, null);
        assertNull(reloaded(idea).getPublishTime());
        assertEquals(1, app.calendar().getUnscheduled().size());
        IdeaFilter youtube = new IdeaFilter();
        youtube.getPlatforms().add(Platform.YOUTUBE);
        assertTrue(app.calendar().getItems(TODAY, TODAY.plusDays(10), youtube, true).isEmpty());
    }

    @Test
    public void entriesAreSavedAndCheckedAndCanStandAlone() {
        Idea idea = idea("Video");
        CalendarEntry entry = new CalendarEntry();
        entry.setTitle("Film day");
        entry.setDate(TODAY.plusDays(1));
        entry.setTime(LocalTime.of(9, 0));
        entry.setIdea(idea);
        app.calendar().add(entry);
        CalendarEntry alone = new CalendarEntry();
        alone.setTitle("Conference");
        app.calendar().add(alone);
        assertRejected("title", "cannot be empty", () -> app.calendar().update(alone, e -> { e.setNotes("half"); e.setTitle(""); }));
        assertEquals("", alone.getNotes());
        app.calendar().update(alone, e -> e.setCompleted(true));
        restart();
        assertEquals(2, app.calendar().getItems(TODAY, TODAY.plusDays(3), new IdeaFilter(), true).size());
        assertEquals("Film day", app.calendar().getEntriesOf(reloaded(idea)).get(0).getTitle());
        assertTrue(model().getEntries().stream().anyMatch(CalendarEntry::isCompleted));
        app.trash().moveToTrash(List.of(reloaded(idea)));
        assertEquals(1, app.calendar().getItems(TODAY, TODAY.plusDays(3), new IdeaFilter(), true).size());
        model().getEntries().stream().filter(CalendarEntry::isCompleted).findFirst().ifPresent(app.calendar()::delete);
        restart();
        assertEquals(1, model().getEntries().size());
    }

    // Export

    @Test
    public void exportsContainTheIdeas() throws IOException {
        Idea idea = idea("Comma, \"quote\"", i -> { i.setPlatform(Platform.X); i.setTalkingPoints(List.of("a", "b")); });
        Path csv = folder.getRoot().toPath().resolve("ideas.csv");
        app.export().exportCsv(List.of(idea), csv);
        String text = Files.readString(csv);
        assertTrue(text, text.contains("\"Comma, \"\"quote\"\"\""));
        assertTrue(text, text.contains("a; b"));
        Path json = folder.getRoot().toPath().resolve("ideas.json");
        app.export().exportJson(List.of(idea), json);
        assertTrue(Files.readString(json).contains("\"Comma, \\\"quote\\\"\""));
        app.trash().moveToTrash(List.of(idea("Secret trash")));
        Path all = folder.getRoot().toPath().resolve("all.json");
        app.export().exportWorkspace(all);
        assertTrue(Files.readString(all).contains("\"ideas\""));
        assertFalse(Files.readString(all).contains("Secret trash"));
        try {
            app.export().exportCsv(List.of(idea), folder.getRoot().toPath().resolve("missing/x.csv"));
            assertTrue("Should fail", false);
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("x.csv"));
        }
    }
}
