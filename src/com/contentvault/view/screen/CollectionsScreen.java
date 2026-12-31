package com.contentvault.view.screen;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import com.contentvault.model.Campaign;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Label;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Switcher;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.TileLayout;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.dialog.LabelDialog;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** Collections group ideas and files by hand. Campaigns group ideas around a goal and a period. */
public class CollectionsScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private boolean showsCampaigns;
    private final JPanel cards = Panels.pad(Panels.with(new TileLayout(260, 4, 14)), 20, 24, 24, 24);
    private final JButton create = Buttons.primary("New collection", "plus", this::create);

    public CollectionsScreen(MainFrame window) {
        super(window, "Collections");
        Switcher<Boolean> kinds = new Switcher<Boolean>(campaigns -> {
            showsCampaigns = campaigns;
            refresh();
        }).add(false, "Collections", "layers").add(true, "Campaigns", "megaphone");
        kinds.setValue(false);
        addAction(kinds);
        create.setEnabled(canEdit());
        addAction(create);
        setContent(Panels.scroll(cards));
    }

    private void create() {
        if (showsCampaigns) {
            new LabelDialog<>(window, new Campaign()).open();
        } else {
            new LabelDialog<>(window, new ContentCollection()).open();
        }
    }

    @Override
    protected void update() {
        create.setText(showsCampaigns ? "New campaign" : "New collection");
        cards.removeAll();
        if (showsCampaigns) {
            model().getCampaigns().forEach(campaign -> cards.add(createCard(campaign)));
        } else {
            model().getCollections().forEach(collection -> cards.add(createCard(collection)));
        }
        boolean empty = cards.getComponentCount() == 0;
        cards.setLayout(empty ? new ColumnLayout(0) : new TileLayout(260, 4, 14));
        if (empty) {
            cards.add(showsCampaigns
                    ? new EmptyState("megaphone", "No campaigns yet", "A campaign groups ideas around one goal, such as a launch, with a start and an end.")
                    : new EmptyState("layers", "No collections yet", "Put ideas and files together in any way you like, for example as a series."));
        }
        revalidate();
        repaint();
    }

    private Card createCard(ContentCollection collection) {
        int ideas = VaultModel.withoutTrashed(collection.getIdeas()).size();
        int files = VaultModel.withoutTrashed(collection.getResources()).size();
        JLabel icon = new JLabel(Icons.get(collection.getIcon(), 18, Theme.color(collection.getColor())));
        return card(collection, icon, count(ideas, "idea") + "  ·  " + count(files, "resource"), null, () -> window.openCollection(collection));
    }

    private Card createCard(Campaign campaign) {
        List<Idea> ideas = VaultModel.withoutTrashed(model().getIdeasIn(campaign));
        long published = ideas.stream().filter(idea -> idea.getStatus() == IdeaStatus.PUBLISHED).count();
        String dates = period(campaign);
        return card(campaign, new JLabel(ShapeIcon.dot(campaign)), published + " of " + count(ideas.size(), "idea") + " published",
                campaign.getStatus().getLabel() + (dates.isEmpty() ? "" : "  ·  " + dates), () -> window.openCampaign(campaign));
    }

    static String count(int number, String noun) {
        return number + " " + noun + (number == 1 ? "" : "s");
    }

    /** For example "1 Feb – 14 Feb". */
    static String period(Campaign campaign) {
        if (campaign.getStartDate() == null && campaign.getEndDate() == null) {
            return "";
        } else if (campaign.getEndDate() == null) {
            return "From " + Dates.inSentence(Dates.day(campaign.getStartDate()));
        } else if (campaign.getStartDate() == null) {
            return "Until " + Dates.inSentence(Dates.day(campaign.getEndDate()));
        }
        return Dates.day(campaign.getStartDate()) + " – " + Dates.day(campaign.getEndDate());
    }

    private Card card(Label label, JLabel icon, String numbers, String extra, Runnable open) {
        JPanel heading = Panels.with(new RowLayout(9));
        heading.add(icon);
        heading.add(Texts.strong(label.getName()), RowLayout.GROW);
        JPopupMenu menu = createMenu(label);
        if (canEdit()) {
            JButton[] more = new JButton[1];
            more[0] = Buttons.icon("ellipsis", "Actions for " + label.getName(), () -> menu.show(more[0], 0, more[0].getHeight()));
            heading.add(more[0]);
        }
        Card card = new Card(new ColumnLayout(6), heading);
        if (!label.getDescription().isBlank()) {
            card.add(new WrappedText(label.getDescription(), Theme.font(Theme.SMALL), Theme.color("muted"), 2));
        }
        if (extra != null) {
            card.add(Texts.secondary(extra));
        }
        card.add(Texts.muted(numbers));
        card.onClick("Open " + label.getName(), open);
        if (canEdit()) {
            card.setComponentPopupMenu(menu);
        }
        return Panels.pad(card, 10, 14, 13, 8);
    }

    private JPopupMenu createMenu(Label label) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem edit = new JMenuItem("Edit…", Icons.get("pencil", 14));
        edit.addActionListener(event -> new LabelDialog<>(window, label).open());
        JMenuItem delete = new JMenuItem("Delete…", Icons.get("trash-2", 14));
        delete.addActionListener(event -> LabelDialog.delete(window, label));
        menu.add(edit);
        menu.add(delete);
        return menu;
    }
}
