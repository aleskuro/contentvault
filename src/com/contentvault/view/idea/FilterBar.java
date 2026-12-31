package com.contentvault.view.idea;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import com.contentvault.model.Choice;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaFilter.When;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Label;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.Topic;
import com.contentvault.model.ContentFormat;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.FilterButton;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.WrapLayout;

/** One button per filter. Each opens a list, and the button then shows what was chosen. */
public class FilterBar extends JPanel {

    private static final long serialVersionUID = 1L;

    /** What ideas can be filtered by. */
    public enum Kind {
        STATUS("Status"), PRIORITY("Priority"), PLATFORM("Platform"), CATEGORY("Category"), TAG("Tag"),
        FORMAT("Format"), PILLAR("Content pillar"), TOPIC("Topic"), CAMPAIGN("Campaign"), COLLECTION("Collection"),
        WHEN("Date");

        private final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    private final transient MainFrame window;
    private final Set<Kind> always;
    private final Set<Kind> onRequest;
    private final transient Runnable whenChanged;
    private transient IdeaFilter filter;
    private boolean listOpen;

    /**
     * @param filter    the filter that the buttons change
     * @param always    filters that always have a button
     * @param onRequest filters behind the "More" button until they are used
     */
    public FilterBar(MainFrame window, IdeaFilter filter, Set<Kind> always, Set<Kind> onRequest, Runnable whenChanged) {
        super(new WrapLayout(6, 6));
        this.window = window;
        this.filter = filter;
        this.always = always;
        this.onRequest = onRequest;
        this.whenChanged = whenChanged;
        setOpaque(false);
        Panels.pad(this, 2, 0, 0, 0); // In line with the search box next to it.
        rebuild();
    }

    public void setFilter(IdeaFilter filter) {
        this.filter = filter;
        rebuild();
    }

    /** Draws the buttons again, for example after a label was renamed. */
    public final void rebuild() {
        if (listOpen) {
            return; // The open list hangs on one of the buttons.
        }
        removeAll();
        Set<Kind> hidden = EnumSet.noneOf(Kind.class);
        for (Kind kind : Kind.values()) {
            boolean used = !chosen(kind).isEmpty();
            if (always.contains(kind) || used) {
                add(button(kind));
            } else if (onRequest.contains(kind)) {
                hidden.add(kind);
            }
        }
        if (!hidden.isEmpty()) {
            JButton[] more = new JButton[1];
            more[0] = Buttons.quiet("More filters", "list-filter", () -> openMore(more[0], hidden));
            FilterButton.makeSmall(more[0]);
            add(more[0]);
        }
        if (filter.getActiveCount() > 0) {
            JButton clear = Buttons.quiet("Clear", "x", () -> {
                String text = filter.getText();
                filter.clear();
                filter.setText(text);
                changed();
            });
            FilterButton.makeSmall(clear);
            add(clear);
        }
        revalidate();
        repaint();
    }

    private void changed() {
        rebuild();
        whenChanged.run();
    }

    private JButton button(Kind kind) {
        JButton[] button = new JButton[1];
        button[0] = Buttons.secondary("", null, () -> openPicker(kind, button[0]));
        FilterButton.show(button[0], kind.label, chosen(kind));
        return button[0];
    }

    private Collection<?> valuesOf(Kind kind) {
        return switch (kind) {
            case STATUS -> filter.getStatuses();
            case PRIORITY -> filter.getPriorities();
            case PLATFORM -> filter.getPlatforms();
            case CATEGORY -> filter.getCategories();
            case TAG -> filter.getTags();
            case FORMAT -> filter.getFormats();
            case PILLAR -> filter.getPillars();
            case TOPIC -> filter.getTopics();
            case CAMPAIGN -> filter.getCampaigns();
            case COLLECTION -> filter.getCollections();
            case WHEN -> filter.getWhen() == When.ANY ? List.of() : List.of(filter.getWhen());
        };
    }

    private List<String> chosen(Kind kind) {
        List<String> names = new ArrayList<>();
        for (Object value : valuesOf(kind)) {
            names.add(value instanceof Choice choice ? choice.getLabel() : ((Label) value).getName());
        }
        return names;
    }

    private void openMore(JButton anchor, Set<Kind> hidden) {
        JPopupMenu menu = new JPopupMenu();
        for (Kind kind : hidden) {
            JMenuItem item = new JMenuItem(kind.label);
            item.addActionListener(event -> openPicker(kind, anchor));
            menu.add(item);
        }
        menu.show(anchor, 0, anchor.getHeight() + 4);
    }

    private void openPicker(Kind kind, JButton anchor) {
        VaultModel model = window.getApp().getModel();
        switch (kind) {
            case STATUS -> choices(anchor, IdeaStatus.values(), filter.getStatuses());
            case PRIORITY -> choices(anchor, Priority.values(), filter.getPriorities());
            case PLATFORM -> choices(anchor, Platform.values(), filter.getPlatforms());
            case FORMAT -> choices(anchor, ContentFormat.values(), filter.getFormats());
            case CATEGORY -> labels(anchor, model.getCategories(), filter.getCategories());
            case TAG -> labels(anchor, model.getTags(), filter.getTags());
            case PILLAR -> labels(anchor, model.getPillars(), filter.getPillars());
            case TOPIC -> labels(anchor, model.getTopics(), filter.getTopics());
            case CAMPAIGN -> labels(anchor, model.getCampaigns(), filter.getCampaigns());
            case COLLECTION -> labels(anchor, model.getCollections(), filter.getCollections());
            case WHEN -> new Picker<>(List.of(When.values()), When::getLabel, when -> null, List.of(filter.getWhen()), false)
                    .onChange(values -> {
                        filter.setWhen(values.get(0));
                        changed();
                    }).open(anchor);
        }
    }

    private <E extends Enum<E> & Choice> void choices(JButton anchor, E[] options, Set<E> target) {
        pick(anchor, List.of(options), Choice::getLabel, ChoiceField::iconOf, target);
    }

    private <L extends Label> void labels(JButton anchor, List<L> options, Set<L> target) {
        if (options.isEmpty()) {
            window.toast("There is nothing to choose from yet");
            return;
        }
        pick(anchor, options, label -> label instanceof Topic topic ? IdeaFields.fullName(topic) : label.getName(),
                ShapeIcon::dot, target);
    }

    private <T> void pick(JButton anchor, List<T> options, Function<T, String> name, Function<T, Icon> icon, Set<T> target) {
        listOpen = true; // It stays open while several values are chosen.
        new Picker<>(options, name, icon, List.copyOf(target), true).onChange(values -> {
            target.clear();
            target.addAll(values);
            whenChanged.run();
        }).whenClosed(() -> {
            listOpen = false;
            rebuild();
        }).open(anchor);
    }
}
