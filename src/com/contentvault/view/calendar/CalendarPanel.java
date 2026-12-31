package com.contentvault.view.calendar;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import com.contentvault.controller.CalendarController.CalendarItem;
import com.contentvault.model.CalendarEntry;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.DragMouse;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Switcher;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.EntryDialog;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** The calendar with its month, week, day and list views. Used on the calendar page and by All Ideas. */
public class CalendarPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int LIST_DAYS = 60;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private enum Mode { MONTH, WEEK, DAY, LIST }

    private final transient MainFrame window;
    private final JLabel title = Texts.heading("");
    private final JPanel body = Panels.with(new BorderLayout());
    private final Switcher<Mode> modes;
    private transient IdeaFilter filter = new IdeaFilter();
    private boolean withDeadlines = true;
    private Mode mode = Mode.MONTH;
    private LocalDate cursor = LocalDate.now();
    private DayArea dropTarget;

    public CalendarPanel(MainFrame window) {
        super(new BorderLayout());
        this.window = window;
        setOpaque(false);
        JPanel header = Panels.with(new RowLayout(6));
        header.add(Buttons.secondary("Today", null, () -> goTo(LocalDate.now())));
        header.add(Buttons.icon("chevron-left", "Earlier", () -> step(-1)));
        header.add(Buttons.icon("chevron-right", "Later", () -> step(1)));
        header.add(title, RowLayout.GROW);
        modes = new Switcher<Mode>(this::setMode)
                .add(Mode.MONTH, "Month", null).add(Mode.WEEK, "Week", null).add(Mode.DAY, "Day", null).add(Mode.LIST, "List", null);
        modes.setValue(mode);
        header.add(modes);
        Panels.pad(header, 10, 24, 10, 24);
        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        body.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                if (mode == Mode.MONTH) {
                    refresh(); // A higher window has room for more items per day.
                }
            }
        });
    }

    public void show(IdeaFilter newFilter, boolean deadlines) {
        filter = newFilter;
        withDeadlines = deadlines;
        refresh();
    }

    private void setMode(Mode newMode) {
        mode = newMode;
        modes.setValue(newMode);
        refresh();
    }

    private void goTo(LocalDate date) {
        cursor = date;
        refresh();
    }

    private void step(int direction) {
        goTo(switch (mode) {
            case MONTH -> cursor.withDayOfMonth(1).plusMonths(direction);
            case WEEK -> cursor.plusWeeks(direction);
            case DAY -> cursor.plusDays(direction);
            case LIST -> cursor.plusDays((long) LIST_DAYS * direction);
        });
    }

    void showDay(LocalDate date) {
        cursor = date;
        setMode(Mode.DAY);
    }

    private List<CalendarItem> itemsBetween(LocalDate from, LocalDate to) {
        return window.getApp().calendar().getItems(from, to, filter, withDeadlines);
    }

    private void refresh() {
        body.removeAll();
        switch (mode) {
            case MONTH -> showMonth();
            case WEEK -> showWeek();
            case DAY -> showList(cursor, cursor, Dates.fullDay(cursor), "Nothing on this day");
            case LIST -> showList(cursor, cursor.plusDays(LIST_DAYS - 1L),
                    SHORT.format(cursor) + " – " + SHORT.format(cursor.plusDays(LIST_DAYS - 1L)), "Nothing in these " + LIST_DAYS + " days");
        }
        body.revalidate();
        body.repaint();
    }

    // Views

    private void showMonth() {
        YearMonth month = YearMonth.from(cursor);
        title.setText(MONTH.format(month));
        LocalDate first = IdeaFilter.startOfWeek(month.atDay(1));
        LocalDate last = IdeaFilter.startOfWeek(month.atEndOfMonth()).plusDays(6);
        int weeks = (int) (java.time.temporal.ChronoUnit.DAYS.between(first, last) + 1) / 7;
        List<CalendarItem> items = itemsBetween(first, last);
        JPanel grid = new JPanel(new GridLayout(weeks, 7, 1, 1));
        int height = Math.max(90, (body.getHeight() - 28) / weeks);
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            DayArea area = new DayArea(this, day, String.valueOf(day.getDayOfMonth()), !YearMonth.from(day).equals(month));
            area.setItems(itemsOn(items, day), height);
            grid.add(area);
        }
        body.add(weekdayNames(), BorderLayout.NORTH);
        body.add(framed(grid), BorderLayout.CENTER);
    }

    private void showWeek() {
        LocalDate monday = IdeaFilter.startOfWeek(cursor);
        title.setText(SHORT.format(monday) + " – " + SHORT.format(monday.plusDays(6)) + " " + monday.plusDays(6).getYear());
        List<CalendarItem> items = itemsBetween(monday, monday.plusDays(6));
        JPanel grid = new JPanel(new GridLayout(1, 7, 1, 1));
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            DayArea area = new DayArea(this, day, String.valueOf(day.getDayOfMonth()), false);
            area.setItems(itemsOn(items, day), Math.max(300, body.getHeight()));
            grid.add(area);
        }
        body.add(weekdayNames(), BorderLayout.NORTH);
        body.add(framed(grid), BorderLayout.CENTER);
    }

    private static List<CalendarItem> itemsOn(List<CalendarItem> items, LocalDate day) {
        return items.stream().filter(item -> item.date().equals(day)).toList();
    }

    private static JPanel weekdayNames() {
        JPanel names = Panels.with(new GridLayout(1, 7));
        for (DayOfWeek day : DayOfWeek.values()) {
            names.add(Panels.pad(Texts.muted(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)), 0, 9, 0, 0));
        }
        return Panels.pad(names, 2, 24, 6, 24);
    }

    /** The lines between days are the background that shows through the gaps. */
    private static JPanel framed(JPanel grid) {
        grid.setBackground(Theme.color("line"));
        Panels.pad(grid, 1, 0, 0, 0);
        JPanel frame = Panels.with(new BorderLayout(), grid);
        return Panels.pad(frame, 0, 24, 0, 24);
    }

    private void showList(LocalDate from, LocalDate to, String titleText, String emptyTitle) {
        title.setText(titleText);
        List<CalendarItem> items = itemsBetween(from, to);
        JPanel list = Panels.column(2);
        LocalDate previous = null;
        for (CalendarItem item : items) {
            if (!item.date().equals(previous) && mode == Mode.LIST) {
                list.add(Panels.pad(Texts.strong(Dates.day(item.date())), previous == null ? 4 : 18, 10, 4, 0));
            }
            previous = item.date();
            list.add(detailedRow(item));
        }
        if (items.isEmpty()) {
            body.add(new EmptyState("calendar-days", emptyTitle, "Schedule an idea or add another entry.",
                    Buttons.secondary("Add to calendar", "calendar-plus", () -> addEntry(from))));
        } else {
            body.add(Panels.scroll(Panels.pad(list, 4, 14, 24, 14)));
        }
    }

    private VaultRow detailedRow(CalendarItem item) {
        VaultRow row = new VaultRow(item.getTitle(), () -> open(item));
        JLabel time = Texts.muted(item.time() == null ? "All day" : Dates.time(item.time()));
        time.setPreferredSize(new java.awt.Dimension(50, time.getPreferredSize().height));
        row.add(time);
        row.add(new JLabel(CalendarEvent.iconOf(item)));
        row.add(Texts.body(item.getTitle()), RowLayout.GROW);
        var platform = item.entry() != null ? item.entry().getPlatform() : item.idea().getPlatform();
        if (platform != null) {
            row.add(Texts.muted(platform.getLabel()));
        }
        row.add(Texts.muted(CalendarEvent.kindText(item)));
        return row;
    }

    // Opening, adding and moving

    private void open(CalendarItem item) {
        if (item.entry() == null) {
            window.openIdea(item.idea());
        } else {
            EntryDialog.edit(window, item.entry()).open();
        }
    }

    CalendarEvent createEvent(CalendarItem item) {
        CalendarEvent event = new CalendarEvent(item, () -> open(item));
        DragMouse.install(event, dropHandler(date -> {
            if (!date.equals(item.date())) {
                window.runWithUndo("Moved to " + Dates.inSentence(Dates.day(date)), () -> window.getApp().calendar().moveTo(item, date));
            }
        }));
        return event;
    }

    /** Makes a list row that schedules its idea when it is dropped on a day. */
    public void installScheduling(javax.swing.JComponent source, Idea idea) {
        DragMouse.install(source, dropHandler(date -> schedule(idea, date)));
    }

    private void schedule(Idea idea, LocalDate date) {
        window.runWithUndo(idea.getKey() + " scheduled for " + Dates.inSentence(Dates.day(date)),
                () -> window.getApp().calendar().schedule(idea, date, idea.getPublishTime()));
    }

    private DragMouse.Handler dropHandler(java.util.function.Consumer<LocalDate> drop) {
        return new DragMouse.Handler() {
            @Override
            public void dragged(Component source, Point point) {
                DayArea next = dayAt(SwingUtilities.convertPoint(source, point, body));
                if (next != dropTarget) {
                    cancelled();
                    dropTarget = next;
                    if (next != null) {
                        next.setTarget(true);
                    }
                }
            }

            @Override
            public void dropped() {
                DayArea day = dropTarget;
                cancelled();
                if (day != null) {
                    drop.accept(day.getDate());
                }
            }

            @Override
            public void cancelled() {
                if (dropTarget != null) {
                    dropTarget.setTarget(false);
                    dropTarget = null;
                }
            }
        };
    }

    private DayArea dayAt(Point onBody) {
        Component component = SwingUtilities.getDeepestComponentAt(body, onBody.x, onBody.y);
        return component instanceof DayArea day ? day : (DayArea) SwingUtilities.getAncestorOfClass(DayArea.class, component);
    }

    void openAddMenu(DayArea day, LocalDate date, Point point) {
        if (!window.canEdit()) {
            return;
        }
        JPopupMenu menu = new JPopupMenu();
        JMenuItem schedule = new JMenuItem("Schedule an idea…", Icons.get("calendar-clock", 14));
        schedule.addActionListener(event -> pickIdea(day, date, point));
        JMenuItem create = new JMenuItem("New idea for this day…", Icons.get("lightbulb", 14));
        create.addActionListener(event -> {
            Idea draft = new Idea();
            draft.setPublishDate(date);
            window.newIdea(draft);
        });
        JMenuItem entry = new JMenuItem("Add another entry…", Icons.get("calendar-plus", 14));
        entry.addActionListener(event -> addEntry(date));
        menu.add(schedule);
        menu.add(create);
        menu.add(entry);
        menu.show(day, point.x, point.y);
    }

    private void pickIdea(DayArea day, LocalDate date, Point point) {
        List<Idea> waiting = window.getApp().calendar().getUnscheduled();
        if (waiting.isEmpty()) {
            window.toast("Every open idea already has a publication date");
            return;
        }
        new Picker<>(waiting, Idea::getTitle, idea -> ShapeIcon.status(idea.getStatus()), List.of(), false)
                .onChange(chosen -> schedule(chosen.get(0), date)).open(day, new Rectangle(point.x, point.y, 260, 1));
    }

    public void addEntry(LocalDate date) {
        if (window.checkCanEdit()) {
            CalendarEntry entry = new CalendarEntry();
            entry.setDate(date);
            EntryDialog.create(window, entry).open();
        }
    }
}
