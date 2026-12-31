package com.contentvault.view.calendar;

import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.contentvault.controller.CalendarController.CalendarItem;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Theme;

/** One day in the month or week view. Items can be dropped on it, and a click on empty space adds something. */
class DayArea extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int LINE = 25;

    private final transient CalendarPanel calendar;
    private final LocalDate date;
    private final boolean faded;
    private final JPanel events = Panels.with(new ColumnLayout(2));
    private boolean target;

    /** @param faded for days of the previous or next month */
    DayArea(CalendarPanel calendar, LocalDate date, String title, boolean faded) {
        super(new BorderLayout(0, 3));
        this.calendar = calendar;
        this.date = date;
        this.faded = faded;
        setOpaque(true);
        Panels.pad(this, 5, 5, 4, 5);
        JLabel label = Texts.muted(title);
        boolean today = date.equals(LocalDate.now());
        label.setFont(today ? Theme.semibold(Theme.SMALL) : Theme.font(Theme.SMALL));
        label.setForeground(Theme.color(today ? "accent" : faded ? "placeholder" : "secondary"));
        Panels.pad(label, 0, 4, 0, 0);
        add(label, BorderLayout.NORTH);
        add(events, BorderLayout.CENTER);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) {
                    calendar.openAddMenu(DayArea.this, date, event.getPoint());
                }
            }
        });
    }

    LocalDate getDate() { return date; }

    void setTarget(boolean target) {
        this.target = target;
        repaint();
    }

    /** Shows the items that fit and a button for the rest. */
    void setItems(List<CalendarItem> items, int height) {
        int lines = Math.max(1, (height - 32) / LINE);
        int shown = items.size() <= lines ? items.size() : Math.max(0, lines - 1);
        events.removeAll();
        for (CalendarItem item : items.subList(0, shown)) {
            events.add(calendar.createEvent(item));
        }
        if (shown < items.size()) {
            JButton more = Buttons.quiet("+" + (items.size() - shown) + " more", null, () -> calendar.showDay(date));
            more.setFont(Theme.font(Theme.TINY));
            more.setMargin(new java.awt.Insets(2, 5, 2, 5));
            more.setHorizontalAlignment(JButton.LEFT);
            events.add(more);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        boolean today = date.equals(LocalDate.now());
        graphics.setColor(Theme.color(target ? "accentSoft" : faded ? "well" : "content"));
        graphics.fillRect(0, 0, getWidth(), getHeight());
        if (today) {
            graphics.setColor(Theme.color("accent"));
            graphics.fillRect(0, 0, getWidth(), 2);
        }
    }
}
