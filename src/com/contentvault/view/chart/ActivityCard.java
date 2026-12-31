package com.contentvault.view.chart;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import com.contentvault.controller.DashboardController;
import com.contentvault.controller.DashboardController.Period;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Switcher;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Theme;

/** Ideas added and published over time, by week or month, as a chart or as a table. */
public class ActivityCard extends Card {

    private static final long serialVersionUID = 1L;
    private static final int WEEKS = 8;
    private static final int MONTHS = 6;

    private final transient DashboardController dashboard;
    private final JLabel summary = Texts.muted("");
    private final JPanel body = Panels.with(new BorderLayout());
    private boolean monthly;
    private boolean asTable;

    public ActivityCard(DashboardController dashboard) {
        super(new ColumnLayout(12));
        this.dashboard = dashboard;
        Switcher<Boolean> period = new Switcher<Boolean>(value -> {
            monthly = value;
            refresh();
        }).add(false, "Weeks", null).add(true, "Months", null);
        Switcher<Boolean> form = new Switcher<Boolean>(value -> {
            asTable = value;
            refresh();
        }).add(false, "Chart", null).add(true, "Table", null);
        period.setValue(false);
        form.setValue(false);
        JPanel heading = Panels.with(new RowLayout(8));
        heading.add(Panels.column(2, Texts.heading("Added and published"), summary), RowLayout.GROW);
        heading.add(period);
        heading.add(form);
        add(heading);
        add(Panels.wrap(14, legend("Added", "chartAdded"), legend("Published", "chartPublished")));
        add(body);
    }

    private static JLabel legend(String name, String color) {
        return Texts.withIcon(Texts.secondary(name), new Square(color));
    }

    public final void refresh() {
        List<Period> periods = monthly ? dashboard.getMonths(LocalDate.now(), MONTHS) : dashboard.getWeeks(LocalDate.now(), WEEKS);
        Period now = periods.get(periods.size() - 1);
        summary.setText((monthly ? "This month: " : "This week: ") + now.added() + " added, " + now.published() + " published");
        body.removeAll();
        if (asTable) {
            body.add(createTable(periods));
        } else {
            ColumnChart chart = new ColumnChart(monthly ? "" : "Week of");
            chart.setPeriods(periods);
            body.add(chart);
        }
        revalidate();
        repaint();
    }

    private JPanel createTable(List<Period> periods) {
        JPanel table = Panels.with(new GridLayout(0, 3, 0, 0));
        addLine(table, Texts.muted(monthly ? "Month" : "Week of"), Texts.muted("Added"), Texts.muted("Published"));
        for (Period period : periods) {
            addLine(table, Texts.body(period.label()), Texts.body(String.valueOf(period.added())), Texts.body(String.valueOf(period.published())));
        }
        return table;
    }

    private static void addLine(JPanel table, JLabel... cells) {
        for (int i = 0; i < cells.length; i++) {
            cells[i].setHorizontalAlignment(i == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
            Panels.pad(cells[i], 4, 0, 5, 0);
            table.add(Panels.line(cells[i], 0, 0, 1, 0));
        }
    }

    /** The colour sample of the legend. */
    private record Square(String color) implements Icon {

        @Override
        public int getIconWidth() { return 10; }

        @Override
        public int getIconHeight() { return 10; }

        @Override
        public void paintIcon(java.awt.Component component, java.awt.Graphics graphics, int x, int y) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.color(color));
            g.fillRoundRect(x, y, 10, 10, 4, 4);
            g.dispose();
        }
    }
}
