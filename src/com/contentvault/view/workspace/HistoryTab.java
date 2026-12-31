package com.contentvault.view.workspace;

import java.time.LocalDate;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.ActivityLog;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;

/** Everything that happened to the idea, newest first. */
public class HistoryTab extends IdeaTab {

    private static final long serialVersionUID = 1L;

    private final JPanel days = Panels.column(4);

    public HistoryTab(IdeaEditor editor) {
        super(editor);
        add(IdeaEditor.section("Activity history", null, days));
    }

    @Override
    public void refresh() {
        List<ActivityLog> history = editor.getApp().ideas().getHistory(editor.getIdea());
        days.removeAll();
        LocalDate day = null;
        for (ActivityLog entry : history) {
            LocalDate date = entry.getCreatedAt().toLocalDate();
            if (!date.equals(day)) {
                days.add(Panels.pad(Texts.muted(Dates.day(date)), day == null ? 2 : 16, 0, 2, 0));
                day = date;
            }
            days.add(createLine(entry));
        }
    }

    private static JPanel createLine(ActivityLog entry) {
        JPanel line = Panels.with(new RowLayout(12, true));
        JLabel time = Texts.muted(Dates.time(entry.getCreatedAt().toLocalTime()));
        time.setPreferredSize(new java.awt.Dimension(40, time.getPreferredSize().height));
        line.add(time);
        boolean onlyDetails = entry.getAction().equals("updated") && !entry.getDetails().isBlank();
        String who = entry.getActorName().isBlank() ? "Someone" : entry.getActorName();
        String what = onlyDetails ? entry.getDetails() : who + " " + entry.getAction() + " this idea"
                + (entry.getDetails().isBlank() ? "" : "\n" + entry.getDetails());
        line.add(WrappedText.body(what), RowLayout.GROW);
        if (onlyDetails) {
            line.add(Texts.muted(who));
        }
        return Panels.pad(line, 5, 0, 5, 0);
    }
}
