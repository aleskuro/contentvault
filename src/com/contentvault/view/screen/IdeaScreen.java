package com.contentvault.view.screen;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;

import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Autosave;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.idea.IdeaMenu;
import com.contentvault.view.idea.SimilarNotice;
import com.contentvault.view.workspace.AssetsTab;
import com.contentvault.view.workspace.CreativeTab;
import com.contentvault.view.workspace.HistoryTab;
import com.contentvault.view.workspace.IdeaEditor;
import com.contentvault.view.workspace.IdeaTab;
import com.contentvault.view.workspace.OverviewTab;
import com.contentvault.view.workspace.PropertiesPanel;
import com.contentvault.view.workspace.RelatedTab;
import com.contentvault.view.workspace.ResearchTab;
import com.contentvault.view.workspace.StrategyTab;

/** The page of one idea: seven tabs with everything about it, and its properties beside them. Changes save by themselves. */
public class IdeaScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final int PROPERTIES_WIDTH = 288;
    /** The tab that was open last, so that stepping through ideas stays on the same part. */
    private static int lastTab;

    private final transient Idea idea;
    private final transient Autosave autosave = new Autosave(() -> setNote("Saved"));
    private final TextBox title = TextBox.title(21);
    private final SimilarNotice similar;
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
    private final transient List<IdeaTab> tabContents = new ArrayList<>();
    private final PropertiesPanel properties;

    public IdeaScreen(MainFrame window, Idea idea) {
        super(window, idea.getKey());
        this.idea = idea;
        similar = new SimilarNotice(window, window::openIdea);
        IdeaEditor editor = new IdeaEditor(window, idea, autosave);
        editor.connect(title, Idea::getTitle, Idea::setTitle, true);

        JButton[] more = new JButton[1];
        more[0] = Buttons.icon("ellipsis", "More actions", () -> {
            leave(); // The actions work with what is saved.
            IdeaMenu.create(window, idea).show(more[0], 0, more[0].getHeight() + 4);
        });
        addAction(more[0]);

        addTab("Overview", new OverviewTab(editor, tabs::setSelectedIndex));
        addTab("Strategic Context", new StrategyTab(editor));
        addTab("Creative Development", new CreativeTab(editor));
        addTab("Research", new ResearchTab(editor));
        addTab("Assets", new AssetsTab(editor));
        addTab("Related Ideas", new RelatedTab(editor));
        addTab("Activity History", new HistoryTab(editor));
        tabs.setSelectedIndex(lastTab);
        tabs.addChangeListener(event -> {
            autosave.flush();
            lastTab = tabs.getSelectedIndex();
            refreshTab();
        });
        tabs.putClientProperty("JTabbedPane.tabAreaInsets", new java.awt.Insets(0, 16, 0, 16));

        JPanel main = Panels.with(new BorderLayout());
        main.add(Panels.pad(Panels.column(8, title, similar), 20, 28, 8, 28), BorderLayout.NORTH);
        main.add(tabs, BorderLayout.CENTER);

        properties = new PropertiesPanel(editor);
        JScrollPane rail = Panels.scroll(properties);
        JPanel side = Panels.line(Panels.with(new BorderLayout(), rail), 0, 1, 0, 0);
        side.setPreferredSize(new Dimension(PROPERTIES_WIDTH, 0));

        JPanel content = Panels.with(new BorderLayout());
        content.add(main, BorderLayout.CENTER);
        content.add(side, BorderLayout.EAST);
        setContent(content);
        Fields.onKey(content, "ctrl D", () -> {
            leave();
            IdeaMenu.duplicate(window, List.of(idea));
        });
    }

    public Idea getIdea() { return idea; }

    private void addTab(String name, IdeaTab tab) {
        tabContents.add(tab);
        tabs.addTab(name, Panels.scroll(tab));
    }

    @Override
    protected void update() {
        autosave.refresh();
        properties.refresh();
        similar.check(idea.getTitle(), idea);
        refreshTab();
        revalidate();
        repaint();
    }

    /** Only the open tab is drawn again. The others follow when they are opened. */
    private void refreshTab() {
        tabContents.get(tabs.getSelectedIndex()).refresh();
        tabs.revalidate();
        tabs.repaint();
    }

    @Override
    public void leave() {
        properties.commit();
        autosave.flush();
    }

    @Override
    public boolean isValidTarget() {
        return !idea.isTrashed() && app.getModel().findIdea(idea.getId()) == idea;
    }
}
