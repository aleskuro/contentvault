package com.contentvault.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.model.CalendarEntry;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.util.Validator;

/** Schedules ideas and manages other calendar entries. */
public class CalendarController extends Controller {

    /** Something shown on a day: an idea's publication, an idea's deadline or an entry. */
    public record CalendarItem(Kind kind, LocalDate date, LocalTime time, Idea idea, CalendarEntry entry) {

        public enum Kind { PUBLICATION, DEADLINE, ENTRY }

        public String getTitle() {
            return entry == null ? idea.getTitle() : entry.getTitle();
        }
    }

    CalendarController(AppContext app) {
        super(app);
    }

    /** Everything between two dates, in date and time order. */
    public List<CalendarItem> getItems(LocalDate from, LocalDate to, IdeaFilter filter, boolean withDeadlines) {
        List<CalendarItem> items = new ArrayList<>();
        for (Idea idea : LinearSearch.findAll(model().getIdeas(), filter::matches)) {
            if (isBetween(idea.getPublishDate(), from, to)) {
                items.add(new CalendarItem(CalendarItem.Kind.PUBLICATION, idea.getPublishDate(), idea.getPublishTime(), idea, null));
            }
            if (withDeadlines && isBetween(idea.getDueDate(), from, to)) {
                items.add(new CalendarItem(CalendarItem.Kind.DEADLINE, idea.getDueDate(), null, idea, null));
            }
        }
        for (CalendarEntry entry : model().getEntries()) {
            if (isBetween(entry.getDate(), from, to) && fits(entry, filter)) {
                items.add(new CalendarItem(CalendarItem.Kind.ENTRY, entry.getDate(), entry.getTime(), entry.getIdea(), entry));
            }
        }
        return MergeSort.sort(items, Comparator.comparing(CalendarItem::date)
                .thenComparing(CalendarItem::time, Comparator.nullsFirst(Comparator.naturalOrder())));
    }

    private static boolean isBetween(LocalDate date, LocalDate from, LocalDate to) {
        return date != null && !date.isBefore(from) && !date.isAfter(to);
    }

    /** An entry follows the filters through its idea. Without one it only shows when nothing is filtered. */
    private static boolean fits(CalendarEntry entry, IdeaFilter filter) {
        if (entry.getIdea() != null) {
            return !entry.getIdea().isTrashed() && filter.matches(entry.getIdea());
        }
        boolean onlyPlatforms = filter.getActiveCount() == filter.getPlatforms().size() && filter.getText().isBlank();
        return onlyPlatforms && (filter.getPlatforms().isEmpty() || filter.getPlatforms().contains(entry.getPlatform()));
    }

    /** Open ideas without a publication date, most urgent first. */
    public List<Idea> getUnscheduled() {
        List<Idea> waiting = LinearSearch.findAll(model().getIdeas(),
                idea -> idea.isActive() && idea.getStatus().isOpen() && idea.getPublishDate() == null);
        return MergeSort.sort(waiting, Comparator.comparing(Idea::getStatus).thenComparing(Idea::getPriority).reversed());
    }

    /** Sets or clears when an idea will be published. */
    public void schedule(Idea idea, LocalDate date, LocalTime time) {
        change(List.of(idea), i -> {
            i.setPublishDate(date);
            i.setPublishTime(date == null ? null : time);
        }, null, (date == null ? "Unscheduled " : "Scheduled ") + idea.getKey());
    }

    /** Moves an item to another day and keeps its time. */
    public void moveTo(CalendarItem item, LocalDate date) {
        switch (item.kind()) {
            case PUBLICATION -> schedule(item.idea(), date, item.time());
            case DEADLINE -> change(List.of(item.idea()), idea -> idea.setDueDate(date), null, "Moved the deadline of " + item.idea().getKey());
            case ENTRY -> update(item.entry(), entry -> entry.setDate(date));
        }
    }

    public CalendarEntry add(CalendarEntry entry) {
        requireEditor();
        check(entry);
        app.getPlanningDao().insert(entry, workspaceId());
        model().getEntries().add(entry);
        model().fireChanged();
        return entry;
    }

    public void update(CalendarEntry entry, Consumer<CalendarEntry> edit) {
        requireEditor();
        CalendarEntry before = new CalendarEntry(entry);
        try {
            edit.accept(entry);
            check(entry);
            entry.touch();
            app.getPlanningDao().update(entry);
        } catch (RuntimeException problem) {
            entry.copyStateFrom(before);
            throw problem;
        }
        model().fireChanged();
    }

    private static void check(CalendarEntry entry) {
        Validator validator = new Validator();
        entry.setTitle(validator.required(entry.getTitle(), "title", "Title", 200));
        validator.check(entry.getDate() != null, "date", "Choose a date");
        validator.throwIfInvalid();
    }

    public void delete(CalendarEntry entry) {
        requireEditor();
        app.getPlanningDao().delete(entry);
        model().getEntries().remove(entry);
        model().fireChanged();
    }

    public List<CalendarEntry> getEntriesOf(Idea idea) {
        return MergeSort.sort(LinearSearch.findAll(model().getEntries(), entry -> entry.getIdea() == idea),
                Comparator.comparing(CalendarEntry::getDate));
    }
}
