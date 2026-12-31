package com.contentvault.view.screen;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.controller.DashboardController.Period;
import com.contentvault.controller.DashboardController.Totals;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Priority;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Page;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.Carousel;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.StatStrip;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.TileLayout;
import com.contentvault.view.idea.IdeaCard;
import com.contentvault.view.idea.IdeaRows;
import com.contentvault.view.theme.Theme;

/** The first page: a welcome, the main numbers, what was added recently and what comes next. */
public class HomeScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final int LIST_LENGTH = 6;

    private final JLabel greeting = Texts.title("");
    private final JLabel summary = Texts.secondary("");
    private final JTextField capture = Fields.text("What's your next idea? Press Enter to save it to the inbox");
    private final JPanel numbers = Panels.column(0);
    private final JLabel addedNote = Texts.muted("");
    private final Carousel carousel = new Carousel(230);
    private final JPanel recent = Panels.column(10);
    private final JPanel lists = Panels.with(new TileLayout(340, 2, 20));

    public HomeScreen(MainFrame window) {
        super(window, "Home");
        addAction(Buttons.secondary("Quick capture", "zap", window::quickCapture));
        addAction(Buttons.primary("New idea", "plus", window::newIdea));
        greeting.setFont(Theme.semibold(24));
        Fields.makeLarge(capture);
        capture.addActionListener(event -> captureIdea());
        capture.setEnabled(canEdit());

        JPanel page = Panels.column(22, Panels.column(5, greeting, summary), capture, numbers, recent, lists);
        Panels.pad(page, 26, 28, 32, 28);
        setContent(Panels.scroll(page));
    }

    private void captureIdea() {
        if (window.run(() -> app.ideas().capture(List.of(capture.getText())))) {
            capture.setText("");
            window.toastWithAction("Saved to the inbox", "Open inbox", () -> window.show(Page.INBOX));
        }
    }

    @Override
    protected void update() {
        LocalDate today = LocalDate.now();
        Totals totals = app.dashboard().getTotals(today);
        greeting.setText(welcome() + ", " + app.getUser().getFirstName());
        summary.setText(describe(totals, app.dashboard().getUpcoming(today, Integer.MAX_VALUE)));
        showNumbers(totals);
        showRecentlyAdded(today);

        lists.removeAll();
        lists.add(section("Coming up", IdeaRows.of(window, app.dashboard().getUpcoming(today, LIST_LENGTH),
                idea -> Dates.dayAndTime(idea.getPublishDate(), idea.getPublishTime()),
                "Nothing is scheduled. Give an idea a publication date and it shows up here.")));
        List<Idea> viewed = VaultModel.withoutTrashed(model().getRecentlyViewed().newestFirst());
        lists.add(section("Recently viewed", IdeaRows.of(window, viewed.subList(0, Math.min(LIST_LENGTH, viewed.size())),
                idea -> idea.getStatus().getLabel(), "Ideas you open show up here.")));
        revalidate();
        repaint();
    }

    private static String welcome() {
        int hour = LocalTime.now().getHour();
        return hour < 5 ? "Welcome back" : hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
    }

    /** One sentence about what needs attention. */
    private static String describe(Totals totals, List<Idea> upcoming) {
        if (totals.total() == 0) {
            return "Welcome to Content Vault. Write down your first idea to get started.";
        }
        LocalDate week = LocalDate.now().plusDays(7);
        long soon = upcoming.stream().filter(idea -> !idea.getPublishDate().isAfter(week)).count();
        List<String> parts = new ArrayList<>();
        parts.add(soon == 0 ? "Nothing is due to publish in the next 7 days" : counted(soon, "idea") + " to publish in the next 7 days");
        if (totals.overdue() > 0) {
            parts.add(counted(totals.overdue(), "deadline") + " missed");
        }
        if (totals.ready() > 0) {
            parts.add(totals.ready() + " ready to produce");
        }
        return String.join("  ·  ", parts);
    }

    private static String counted(long count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }

    private void showNumbers(Totals totals) {
        numbers.removeAll();
        numbers.add(new StatStrip()
                .add("Total ideas", totals.total(), totals.newThisWeek() + " new this week", () -> window.openIdeas(new IdeaFilter()))
                .add("In development", totals.inDevelopment(), null, () -> openStatus(IdeaStatus.DEVELOPING))
                .add("Ready", totals.ready(), null, () -> openStatus(IdeaStatus.READY))
                .add("In production", totals.inProduction(), null, () -> openStatus(IdeaStatus.IN_PRODUCTION))
                .add("Published", totals.published(), null, () -> openStatus(IdeaStatus.PUBLISHED))
                .add("High priority", totals.highPriority(), totals.overdue() + " overdue", () -> window.openIdeas(filter -> {
                    filter.getPriorities().addAll(List.of(Priority.HIGH, Priority.URGENT));
                    filter.getStatuses().addAll(java.util.Arrays.stream(IdeaStatus.values()).filter(IdeaStatus::isOpen).toList());
                })));
    }

    private void openStatus(IdeaStatus status) {
        window.openIdeas(filter -> filter.getStatuses().add(status));
    }

    /** The cards come from a queue that keeps the ten newest ideas. */
    private void showRecentlyAdded(LocalDate today) {
        List<Idea> newest = VaultModel.withoutTrashed(model().getRecentlyAdded().newestFirst());
        recent.removeAll();
        if (newest.isEmpty()) {
            recent.add(new Card(new ColumnLayout(0), new EmptyState("lightbulb", "No ideas yet",
                    "Type one in the box above, or open the full form.", Buttons.primary("New idea", "plus", window::newIdea))));
            return;
        }
        Period week = app.dashboard().getWeeks(today, 1).get(0);
        Period month = app.dashboard().getMonths(today, 1).get(0);
        addedNote.setText(week.added() + " this week  ·  " + month.added() + " this month");
        recent.add(Panels.sides(Panels.row(12, Texts.heading("Recently added"), addedNote), carousel.getArrows()));
        carousel.setCards(newest.stream().map(idea -> new IdeaCard(idea, true, null, () -> window.openIdea(idea))).toList());
        recent.add(carousel);
    }

    private static JPanel section(String title, JPanel content) {
        Card card = new Card(new ColumnLayout(6), Panels.pad(Texts.heading(title), 2, 6, 2, 0), content);
        return Panels.pad(card, 12, 10, 10, 10);
    }
}
