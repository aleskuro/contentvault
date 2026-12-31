package com.contentvault.view.screen;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Campaign;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.dialog.LabelDialog;
import com.contentvault.view.idea.IdeaCard;
import com.contentvault.view.idea.IdeaMenu;
import com.contentvault.view.theme.Theme;

/** One campaign: its goal, its dates, how far it is, and its ideas. */
public class CampaignScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final transient Campaign campaign;
    private final JPanel page = Panels.pad(Panels.column(20), 20, 24, 28, 24);

    public CampaignScreen(MainFrame window, Campaign campaign) {
        super(window, campaign.getName());
        this.campaign = campaign;
        if (canEdit()) {
            JButton[] add = new JButton[1];
            add[0] = Buttons.secondary("Add ideas", "plus", () -> pickIdea(add[0]));
            addAction(Buttons.icon("trash-2", "Delete this campaign", () -> LabelDialog.delete(window, campaign)));
            addAction(Buttons.icon("pencil", "Edit this campaign", () -> new LabelDialog<>(window, campaign).open()));
            addAction(add[0]);
            addAction(Buttons.primary("New idea", "plus", () -> {
                Idea draft = new Idea();
                draft.getCampaigns().add(campaign);
                window.newIdea(draft);
            }));
        }
        setContent(Panels.scroll(page));
    }

    private void pickIdea(JButton anchor) {
        List<Idea> choices = model().getExistingIdeas().stream().filter(idea -> !idea.getCampaigns().contains(campaign)).toList();
        if (choices.isEmpty()) {
            window.toast("Every idea is already in this campaign");
            return;
        }
        new Picker<>(choices, Idea::getTitle, idea -> ShapeIcon.status(idea.getStatus()), List.of(), false)
                .onChange(chosen -> window.run(() -> app.organization().addToCampaign(campaign, chosen))).open(anchor);
    }

    @Override
    public boolean isValidTarget() { return model().getCampaigns().contains(campaign); }

    @Override
    protected void update() {
        List<Idea> ideas = VaultModel.withoutTrashed(model().getIdeasIn(campaign));
        String dates = CollectionsScreen.period(campaign);
        setTitle(campaign.getName());
        setNote(campaign.getStatus().getLabel() + (dates.isEmpty() ? "" : "  ·  " + dates));
        page.removeAll();
        if (!campaign.getGoal().isBlank() || !campaign.getDescription().isBlank()) {
            JPanel text = Panels.column(6);
            if (!campaign.getGoal().isBlank()) {
                text.add(new WrappedText(campaign.getGoal(), Theme.semibold(16), Theme.color("text"), 4));
            }
            if (!campaign.getDescription().isBlank()) {
                text.add(new WrappedText(campaign.getDescription(), Theme.font(Theme.BODY), Theme.color("secondary"), 8));
            }
            page.add(text);
        }
        if (ideas.isEmpty()) {
            page.add(new EmptyState("megaphone", "No ideas in this campaign yet", "Add existing ideas or write a new one."));
        } else {
            page.add(createProgress(ideas));
            page.add(createList(ideas));
        }
        revalidate();
        repaint();
    }

    private static Card createProgress(List<Idea> ideas) {
        Map<IdeaStatus, Integer> counts = new EnumMap<>(IdeaStatus.class);
        ideas.forEach(idea -> counts.merge(idea.getStatus(), 1, Integer::sum));
        JPanel legend = Panels.wrap(16);
        counts.forEach((status, count) -> legend.add(Texts.withIcon(Texts.secondary(status.getLabel() + " " + count), ShapeIcon.status(status))));
        int published = counts.getOrDefault(IdeaStatus.PUBLISHED, 0);
        return new Card(new ColumnLayout(12), Panels.sides(Texts.heading("Progress"),
                Texts.muted(published + " of " + CollectionsScreen.count(ideas.size(), "idea") + " published")), new ProgressBar(counts), legend);
    }

    private JPanel createList(List<Idea> ideas) {
        JPanel rows = Panels.column(0);
        for (Idea idea : ideas) {
            VaultRow row = new VaultRow(idea.getTitle(), () -> window.openIdea(idea));
            row.setComponentPopupMenu(IdeaMenu.create(window, idea));
            row.add(new JLabel(ShapeIcon.status(idea.getStatus())));
            row.add(Texts.muted(idea.getKey()));
            row.add(Texts.body(idea.getTitle()), RowLayout.GROW);
            JLabel date = IdeaCard.dateLabel(idea);
            if (date != null) {
                row.add(date);
            }
            if (canEdit()) {
                row.add(Buttons.icon("x", "Remove from this campaign",
                        () -> window.run(() -> app.organization().removeFromCampaign(campaign, List.of(idea)))));
            }
            rows.add(row);
        }
        return Panels.column(6, Texts.heading("Ideas"), rows);
    }

    /** One bar, split by status in the order of the workflow. */
    private static final class ProgressBar extends JComponent {

        private static final long serialVersionUID = 1L;
        private final transient Map<IdeaStatus, Integer> counts;

        ProgressBar(Map<IdeaStatus, Integer> counts) {
            this.counts = counts;
        }

        @Override
        public Dimension getPreferredSize() { return new Dimension(100, 10); }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            int seen = 0;
            for (Map.Entry<IdeaStatus, Integer> entry : counts.entrySet()) {
                int start = Math.round(getWidth() * (float) seen / total);
                seen += entry.getValue();
                int end = Math.round(getWidth() * (float) seen / total);
                Color color = Theme.color(entry.getKey());
                g.setColor(color);
                g.fillRoundRect(start, 0, Math.max(4, end - start - 2), getHeight(), 6, 6);
            }
            g.dispose();
        }
    }
}
