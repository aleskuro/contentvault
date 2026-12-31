package com.contentvault.view.settings;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Category;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.FocusKeeper;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.ShortcutsDialog;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** The settings: a list of sections on the left and the open one on the right. */
public class SettingsPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int LIST_WIDTH = 210;
    private static final int WIDEST = 720;

    /** The section that was open last, also after the window was rebuilt for another theme. */
    private static String open = "Profile";

    private final transient Map<String, Supplier<SettingsSection>> sections = new LinkedHashMap<>();
    private final Map<String, String> icons = new LinkedHashMap<>();
    private final JPanel list = Panels.pad(Panels.column(1), 16, 12, 16, 12);
    private final JPanel stage = Panels.with(new BorderLayout());
    private SettingsSection section;

    public SettingsPanel(MainFrame window) {
        super(new BorderLayout());
        setOpaque(false);
        VaultModel model = window.getApp().getModel();
        add("Profile", "user", () -> new ProfileSection(window));
        add("Workspace", "users", () -> new WorkspaceSection(window));
        add("Categories", "folder", () -> new LabelSection<>(window, "Categories", "What kind of content it is. Every idea has at most one.",
                model::getCategories, Category::new, (filter, label) -> filter.getCategories().add(label)));
        add("Tags", "tags", () -> new LabelSection<>(window, "Tags", "Short keywords for ideas, files and research. Use as many as you like.",
                model::getTags, Tag::new, (filter, label) -> filter.getTags().add(label)));
        add("Content pillars", "target", () -> new LabelSection<>(window, "Content pillars", "The few big themes that everything you publish supports.",
                model::getPillars, ContentPillar::new, (filter, label) -> filter.getPillars().add(label)));
        add("Topics", "hash", () -> new LabelSection<>(window, "Topics", "Subjects, which can have subtopics.",
                model::getTopics, Topic::new, (filter, label) -> filter.getTopics().add(label)));
        add("Templates", "layout-template", () -> new TemplateSection(window));
        add("Appearance", "palette", () -> new AppearanceSection(window));
        add("Export and data", "download", () -> new DataSection(window));
        add("Shortcuts", "keyboard", () -> new SettingsSection(window, "Keyboard shortcuts", null, ShortcutsDialog.createList()) {
            private static final long serialVersionUID = 1L;
        });
        JPanel side = Panels.line(Panels.with(new BorderLayout(), Panels.scroll(list)), 0, 0, 0, 1);
        side.setPreferredSize(new Dimension(LIST_WIDTH, 0));
        add(side, BorderLayout.WEST);
        add(stage, BorderLayout.CENTER);
        open(open);
    }

    private void add(String name, String icon, Supplier<SettingsSection> create) {
        sections.put(name, create);
        icons.put(name, icon);
    }

    /** Opens a section by its name in the list. */
    public final void open(String name) {
        open = name;
        section = sections.get(name).get();
        list.removeAll();
        for (String other : sections.keySet()) {
            VaultRow row = new VaultRow(other, () -> FocusKeeper.keep(this, () -> open(other)));
            boolean chosen = other.equals(name);
            row.setSelected(chosen);
            Panels.pad(row, 7, 10, 7, 10);
            row.add(new JLabel(Icons.get(icons.get(other), 15, Theme.color(chosen ? "accent" : "muted"))));
            row.add(chosen ? Texts.strong(other) : Texts.secondary(other), RowLayout.GROW);
            list.add(row);
        }
        stage.removeAll();
        stage.add(Panels.scroll(Panels.pad(Panels.with(new NarrowLayout(), section), 22, 32, 36, 32)));
        refresh();
    }

    public final void refresh() {
        section.refresh();
        revalidate();
        repaint();
    }

    /** Keeps forms readable in a wide window. */
    private static final class NarrowLayout extends ColumnLayout {

        NarrowLayout() {
            super(0);
        }

        @Override
        protected int arrange(java.util.List<java.awt.Component> components, java.awt.Rectangle area, boolean apply) {
            return super.arrange(components, new java.awt.Rectangle(area.x, area.y, Math.min(WIDEST, area.width), area.height), apply);
        }
    }
}
