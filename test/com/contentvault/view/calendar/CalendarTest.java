package com.contentvault.view.calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.junit.Test;

import com.contentvault.model.CalendarEntry;
import com.contentvault.model.Idea;
import com.contentvault.model.Platform;
import com.contentvault.model.Role;
import com.contentvault.view.Page;
import com.contentvault.view.ViewTestBase;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.EntryDialog;

/** The calendar page: planning by dragging, the four views, and other entries. */
public class CalendarTest extends ViewTestBase {

    /** In the middle of the month, so the days around it are always visible. */
    private static final LocalDate DAY = LocalDate.now().withDayOfMonth(15);

    private Idea planned(String title, LocalDate date) {
        return idea(title, idea -> idea.setPublishDate(date));
    }

    private DayArea day(LocalDate date) {
        return findAll(window.getCurrent(), DayArea.class).stream().filter(day -> day.getDate().equals(date)).findFirst().orElseThrow();
    }

    private CalendarEvent event(Idea idea) {
        return findAll(window.getCurrent(), CalendarEvent.class).stream().filter(event -> event.getItem().idea() == idea).findFirst().orElseThrow();
    }

    private List<String> events() {
        return findAll(window.getCurrent(), CalendarEvent.class).stream().map(event -> event.getItem().getTitle()).toList();
    }

    @Test
    public void aPublicationMovesWithTheMouse() {
        Idea idea = planned("Launch video", DAY);
        idea.setPublishTime(LocalTime.of(9, 30));
        show(Page.CALENDAR);
        drag(event(idea), day(DAY.plusDays(3)), 20, 60);
        assertEquals(DAY.plusDays(3), idea.getPublishDate());
        assertEquals("The time stays", LocalTime.of(9, 30), idea.getPublishTime());
        assertEquals(day(DAY.plusDays(3)), javax.swing.SwingUtilities.getAncestorOfClass(DayArea.class, event(idea)));

        click("Undo");
        assertEquals(DAY, idea.getPublishDate());
        restart();
        assertEquals(DAY, reloaded(idea).getPublishDate());
    }

    @Test
    public void droppingOnTheSameDayChangesNothing() {
        Idea idea = planned("Stays", DAY);
        show(Page.CALENDAR);
        var before = window.latestChange();
        drag(event(idea), day(DAY), 30, 40);
        assertEquals(before, window.latestChange());
        assertEquals("", toast());
    }

    @Test
    public void anIdeaWithoutADateIsScheduledByDroppingIt() {
        Idea idea = idea("Needs a day");
        show(Page.CALENDAR);
        drag(find(VaultRow.class, "Needs a day"), day(DAY), 30, 40);
        assertEquals(DAY, idea.getPublishDate());
        assertTrue(isShown("Every open idea has a publication date."));
        assertTrue(toast().startsWith("CV-1 scheduled for "));
    }

    @Test
    public void aViewerCannotMoveAnything() {
        Idea idea = planned("Fixed", DAY);
        idea("Waiting");
        model().getWorkspace().setRole(Role.VIEWER);
        createWindow();
        show(Page.CALENDAR);
        drag(event(idea), day(DAY.plusDays(1)), 20, 60);
        assertEquals(DAY, idea.getPublishDate());
        drag(find(VaultRow.class, "Waiting"), day(DAY), 30, 40);
        assertEquals(1, app.calendar().getUnscheduled().size());
    }

    @Test
    public void everyViewShowsTheSameItems() {
        planned("Launch video", LocalDate.now());
        show(Page.CALENDAR);
        assertEquals(List.of("Launch video"), events());
        click("Week");
        assertEquals(List.of("Launch video"), events());
        click("Day");
        assertTrue(isShown("Launch video"));
        click("Later");
        assertFalse(isShown("Launch video"));
        assertTrue(isShown("Nothing on this day"));
        click("Today");
        assertTrue(isShown("Launch video"));
        click("List");
        assertTrue(isShown("Launch video"));
    }

    @Test
    public void stepsThroughMonthsAndBack() {
        DateTimeFormatter month = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
        show(Page.CALENDAR);
        for (int i = 0; i < 14; i++) {
            click("Earlier");
        }
        assertTrue(isShown(month.format(LocalDate.now().withDayOfMonth(1).minusMonths(14))));
        click("Today");
        assertTrue(isShown(month.format(LocalDate.now())));
    }

    @Test
    public void aFullDayOpensWithOneClick() {
        for (int i = 1; i <= 9; i++) {
            planned("Post " + i, DAY);
        }
        show(Page.CALENDAR);
        int shown = events().size();
        click("+" + (9 - shown) + " more");
        assertEquals(9, findAll(window.getCurrent(), VaultRow.class).stream().filter(row -> nameOf(row).startsWith("Post ")).count());
    }

    @Test
    public void filtersAndDeadlines() {
        idea("Only a deadline", idea -> idea.setDueDate(DAY));
        idea("On a platform", idea -> {
            idea.setPublishDate(DAY);
            idea.setPlatform(Platform.YOUTUBE);
        });
        show(Page.CALENDAR);
        assertEquals(2, events().size());
        click(find(javax.swing.JCheckBox.class, "Deadlines"));
        assertEquals(List.of("On a platform"), events());
        click(find(javax.swing.JCheckBox.class, "Deadlines"));
        click("Platform");
        choose("YouTube");
        assertEquals(List.of("On a platform"), events());
    }

    @Test
    public void otherEntriesAreCheckedAndSaved() {
        Idea idea = idea("Belongs together");
        show(Page.CALENDAR);
        CalendarEntry draft = new CalendarEntry();
        draft.setDate(DAY);
        answer(() -> {
            click("Save");
            assertTrue(texts().contains("Title cannot be empty"));
            type("Title", "  Film the intro ");
            type("Date", "tomorrowish");
            click("Save");
            assertTrue("It stays open", model().getEntries().isEmpty());
            type("Date", DAY.plusDays(1).toString());
            type("Time", "14:05");
            choose("Belongs to", "Belongs together");
            click("Save");
        });
        EntryDialog.create(window, draft).open();
        CalendarEntry saved = model().getEntries().get(0);
        assertEquals("Film the intro", saved.getTitle());
        assertEquals(LocalTime.of(14, 5), saved.getTime());
        assertEquals(idea, saved.getIdea());
        assertEquals(List.of("Film the intro"), events());

        answer(() -> {
            type("Time", "");
            click("Save");
        });
        click(findAll(window.getCurrent(), CalendarEvent.class).get(0));
        assertNull(saved.getTime());
        answer("Delete");
        answer(() -> { });
        click(findAll(window.getCurrent(), CalendarEvent.class).get(0));
        assertEquals("Closing the question keeps the entry", 1, model().getEntries().size());
    }

    @Test
    public void theCalendarOfAllIdeasUsesItsFilters() {
        planned("Shown", DAY);
        Idea other = planned("Hidden", DAY);
        window.openIdeas(filter -> filter.setText("shown"));
        settle();
        click("Calendar");
        assertEquals(List.of("Shown"), events());
        findAll(window.getCurrent(), javax.swing.JTextField.class).get(0).setText("");
        waitUntil("both ideas are shown", () -> events().size() == 2);
        drag(event(other), day(DAY.plusDays(1)), 20, 60);
        assertEquals(DAY.plusDays(1), other.getPublishDate());
    }
}
