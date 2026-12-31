package com.contentvault.view.component;

import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import com.contentvault.model.IdeaFilter;
import com.contentvault.view.theme.Theme;

/** A small month calendar for choosing one day. The arrow keys move between days. */
public class MonthPicker extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final int WEEKS = 6;

    private final transient Consumer<LocalDate> whenChosen;
    private final LocalDate chosen;
    private LocalDate cursor;
    private final JLabel title = Texts.strong("");
    private final JPanel days = new JPanel(new GridLayout(WEEKS + 1, 7, 1, 1));

    public MonthPicker(LocalDate chosen, Consumer<LocalDate> whenChosen) {
        super(new ColumnLayout(6));
        this.whenChosen = whenChosen;
        this.chosen = chosen;
        cursor = chosen == null ? LocalDate.now() : chosen;
        setOpaque(false);
        setFocusable(true);
        Panels.pad(this, 8, 10, 8, 10);
        days.setOpaque(false);

        JPanel header = Panels.with(new RowLayout(2));
        header.add(title, RowLayout.GROW);
        header.add(Buttons.icon("chevron-left", "Previous month", () -> show(cursor.minusMonths(1))));
        header.add(Buttons.icon("chevron-right", "Next month", () -> show(cursor.plusMonths(1))));
        add(header);
        add(days);

        JPanel shortcuts = Panels.with(new RowLayout(2));
        shortcuts.add(shortcut("Today", LocalDate.now()));
        shortcuts.add(shortcut("Tomorrow", LocalDate.now().plusDays(1)));
        shortcuts.add(shortcut("Next week", IdeaFilter.startOfWeek(LocalDate.now()).plusWeeks(1)));
        shortcuts.add(shortcut("Clear", null));
        add(shortcuts);

        Fields.onKey(this, "LEFT", () -> show(cursor.minusDays(1)));
        Fields.onKey(this, "RIGHT", () -> show(cursor.plusDays(1)));
        Fields.onKey(this, "UP", () -> show(cursor.minusWeeks(1)));
        Fields.onKey(this, "DOWN", () -> show(cursor.plusWeeks(1)));
        Fields.onKey(this, "PAGE_UP", () -> show(cursor.minusMonths(1)));
        Fields.onKey(this, "PAGE_DOWN", () -> show(cursor.plusMonths(1)));
        Fields.onKey(this, "ENTER", () -> whenChosen.accept(cursor));
        show(cursor);
    }

    private JButton shortcut(String text, LocalDate date) {
        JButton button = Buttons.quiet(text, null, () -> whenChosen.accept(date));
        button.setFont(Theme.font(Theme.SMALL));
        return button;
    }

    private void show(LocalDate day) {
        cursor = day;
        YearMonth month = YearMonth.from(day);
        title.setText(MONTH.format(month));
        days.removeAll();
        for (DayOfWeek weekday : DayOfWeek.values()) {
            JLabel name = Texts.muted(weekday.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).substring(0, 2));
            name.setHorizontalAlignment(SwingConstants.CENTER);
            days.add(name);
        }
        LocalDate first = IdeaFilter.startOfWeek(month.atDay(1));
        for (int i = 0; i < WEEKS * 7; i++) {
            days.add(dayButton(first.plusDays(i), month));
        }
        days.revalidate();
        days.repaint();
    }

    private JButton dayButton(LocalDate date, YearMonth month) {
        JButton button = Buttons.quiet(String.valueOf(date.getDayOfMonth()), null, () -> whenChosen.accept(date));
        button.setMargin(new Insets(5, 0, 5, 0));
        button.setFocusable(false); // The arrow keys belong to the calendar itself.
        button.setSelected(date.equals(cursor));
        button.getAccessibleContext().setAccessibleName(date.toString());
        boolean today = date.equals(LocalDate.now());
        button.setFont(today || date.equals(chosen) ? Theme.semibold(Theme.SMALL) : Theme.font(Theme.SMALL));
        button.setForeground(Theme.color(today || date.equals(chosen) ? "accent"
                : YearMonth.from(date).equals(month) ? "text" : "placeholder"));
        return button;
    }
}
