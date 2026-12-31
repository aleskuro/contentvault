package com.contentvault.view.calendar;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.JLabel;

import com.contentvault.controller.CalendarController.CalendarItem;
import com.contentvault.model.EntryType;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** One item on a calendar day. The icon tells publications, deadlines and other entries apart. */
class CalendarEvent extends VaultRow {

    private static final long serialVersionUID = 1L;

    private final transient CalendarItem item;

    CalendarEvent(CalendarItem item, Runnable open) {
        super(describe(item), open);
        this.item = item;
        setLayout(new RowLayout(5));
        Panels.pad(this, 3, 6, 3, 6);
        add(new JLabel(iconOf(item)));
        JLabel title = Texts.body(item.getTitle());
        title.setFont(Theme.font(Theme.SMALL));
        boolean finished = item.entry() != null && item.entry().isCompleted();
        title.setForeground(Theme.color(finished ? "placeholder" : "text"));
        add(title, RowLayout.GROW);
        if (item.time() != null) {
            JLabel time = Texts.muted(Dates.time(item.time()));
            time.setFont(Theme.font(Theme.TINY));
            add(time);
        }
    }

    CalendarItem getItem() { return item; }

    static Icon iconOf(CalendarItem item) {
        return switch (item.kind()) {
            case PUBLICATION -> ShapeIcon.status(item.idea().getStatus());
            case DEADLINE -> Icons.get("clock", 13, Theme.color(item.idea().isOverdue(java.time.LocalDate.now()) ? "danger" : "muted"));
            case ENTRY -> item.entry().isCompleted() ? Icons.get("circle-check", 13, Theme.color("success"))
                    : Icons.get(iconName(item.entry().getType()), 13, Theme.color("muted"));
        };
    }

    private static String iconName(EntryType type) {
        return switch (type) {
            case CROSSPOST -> "refresh-cw";
            case MILESTONE -> "flag";
            case TASK -> "list-checks";
            case EVENT -> "calendar";
        };
    }

    /** What kind of item this is, in words. */
    static String kindText(CalendarItem item) {
        return switch (item.kind()) {
            case PUBLICATION -> "Publish · " + item.idea().getStatus().getLabel();
            case DEADLINE -> "Deadline";
            case ENTRY -> item.entry().getType().getLabel();
        };
    }

    private static String describe(CalendarItem item) {
        return kindText(item) + ": " + item.getTitle() + ", " + Dates.dayAndTime(item.date(), item.time());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(item.kind() == CalendarItem.Kind.PUBLICATION
                ? Theme.mix(Theme.color("content"), Theme.color(item.idea().getStatus()), 0.13) : Theme.color("hover"));
        g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
        g.dispose();
        super.paintComponent(graphics);
    }
}
