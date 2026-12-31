package com.contentvault.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicGraphicsUtils;

import com.contentvault.controller.AppContext;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.SavedView;
import com.contentvault.model.VaultModel;
import com.contentvault.model.Workspace;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;
import com.formdev.flatlaf.FlatClientProperties;

/** The menu on the left: workspace, search, pages and saved views. */
class Sidebar extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int WIDTH = 228;

    private final transient MainFrame window;
    private final transient AppContext app;
    private final JButton workspaceButton;
    private final NavButton search;
    private final Map<Page, NavButton> pages = new EnumMap<>(Page.class);
    private final JPanel savedViews = new JPanel(new ColumnLayout(1));

    Sidebar(MainFrame window) {
        super(new BorderLayout());
        this.window = window;
        this.app = window.getApp();
        setBackground(Theme.color("sidebar"));
        setPreferredSize(new Dimension(WIDTH, 0));
        Panels.line(this, 0, 0, 0, 1);

        workspaceButton = Buttons.quiet("", null, this::openWorkspaceMenu);
        workspaceButton.setIcon(Icons.logo(22));
        workspaceButton.setIconTextGap(9);
        workspaceButton.setFont(Theme.semibold(Theme.BODY));
        workspaceButton.setForeground(Theme.color("text"));
        workspaceButton.setHorizontalAlignment(SwingConstants.LEFT);
        workspaceButton.setToolTipText("Workspaces and account");

        JPanel top = Panels.with(new RowLayout(4));
        top.add(workspaceButton, RowLayout.GROW);
        top.add(Buttons.icon("plus", "New idea (Ctrl+N)", window::newIdea));

        JPanel items = Panels.column(1);
        search = new NavButton("Search", "search", () -> window.openSearch(""));
        search.setHint("Ctrl K");
        items.add(search);
        for (Page page : Page.values()) {
            if (page == Page.COLLECTIONS || page.isSecondary() && !pages.containsKey(Page.ARCHIVE)) {
                items.add(gap());
            }
            NavButton button = new NavButton(page.getTitle(), page.getIcon(), () -> window.show(page));
            pages.put(page, button);
            items.add(button);
        }
        savedViews.setOpaque(false);
        items.add(savedViews);

        JPanel content = Panels.column(12, top, items);
        Panels.pad(content, 10, 10, 16, 10);
        add(Panels.scroll(content));
    }

    private static JPanel gap() {
        return Panels.pad(Panels.row(0), 5, 0, 5, 0);
    }

    /** @param current the page to highlight, or null while the search is open */
    void refresh(Page current) {
        VaultModel model = app.getModel();
        workspaceButton.setText(model.getWorkspace().getName());
        pages.forEach((page, button) -> button.setSelected(page == current));
        search.setSelected(current == null);
        pages.get(Page.INBOX).setHint(countText(model.getColumn(IdeaStatus.INBOX).size()));
        pages.get(Page.IDEAS).setHint(countText(model.getActiveIdeas().size()));
        pages.get(Page.TRASH).setHint(countText(app.trash().getTrash().size()));

        savedViews.removeAll();
        List<SavedView> views = model.getSavedViews().stream().filter(view -> view.getScope() == SavedView.Scope.IDEAS).toList();
        if (!views.isEmpty()) {
            JLabel heading = Texts.muted("Saved views");
            savedViews.add(Panels.pad(heading, 16, 9, 5, 0));
        }
        for (SavedView view : views) {
            NavButton button = new NavButton(view.getName(), "bookmark",
                    () -> window.openIdeas(IdeaFilter.fromQuery(view.getQuery(), app.getModel())));
            JPopupMenu menu = new JPopupMenu();
            JMenuItem delete = new JMenuItem("Delete saved view", Icons.get("trash-2", 14));
            delete.addActionListener(event -> window.run(() -> app.ideas().deleteView(view)));
            menu.add(delete);
            button.setComponentPopupMenu(menu);
            savedViews.add(button);
        }
        savedViews.revalidate();
        repaint();
    }

    private static String countText(int count) {
        return count == 0 ? "" : String.format("%,d", count);
    }

    private void openWorkspaceMenu() {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem account = new JMenuItem("Signed in as " + app.getUser().getName());
        account.setEnabled(false);
        menu.add(account);
        menu.addSeparator();
        for (Workspace workspace : app.workspaces().getWorkspaces()) {
            boolean open = workspace.getId() == app.getModel().getWorkspace().getId();
            JMenuItem item = Texts.plain(new JMenuItem());
            item.setText(workspace.getName());
            item.setIcon(open ? Icons.get("check", 14, Theme.color("accent")) : Icons.get("briefcase", 14));
            item.addActionListener(event -> window.switchWorkspace(workspace));
            menu.add(item);
        }
        menu.add(menuItem("New workspace…", "plus", this::createWorkspace));
        menu.addSeparator();
        menu.add(menuItem("Settings", "settings", () -> window.show(Page.SETTINGS)));
        menu.add(menuItem("Sign out", "log-out", window::signOut));
        menu.show(workspaceButton, 0, workspaceButton.getHeight() + 4);
    }

    private static JMenuItem menuItem(String text, String icon, Runnable action) {
        JMenuItem item = new JMenuItem(text, Icons.get(icon, 14));
        item.addActionListener(event -> action.run());
        return item;
    }

    private void createWorkspace() {
        Workspace[] created = new Workspace[1];
        if (Dialogs.ask(window, "New workspace", "Name", "", "Create", name -> created[0] = app.workspaces().create(name))) {
            window.switchWorkspace(created[0]);
        }
    }

    /** A page button with a number or a key at the right edge. */
    private static final class NavButton extends JButton {

        private static final long serialVersionUID = 1L;
        private String hint = "";

        NavButton(String text, String icon, Runnable action) {
            Texts.plain(this);
            setText(text);
            setIcon(Icons.get(icon, 16));
            setIconTextGap(10);
            setHorizontalAlignment(LEFT);
            setMargin(new Insets(6, 9, 6, 9));
            setForeground(Theme.color("secondary"));
            putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
            addActionListener(event -> action.run());
        }

        void setHint(String hint) {
            this.hint = hint;
            repaint();
        }

        @Override
        public void setSelected(boolean selected) {
            super.setSelected(selected);
            setForeground(Theme.color(selected ? "text" : "secondary"));
            setFont(selected ? Theme.semibold(Theme.BODY) : Theme.font(Theme.BODY));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            graphics.setFont(Theme.font(Theme.TINY));
            graphics.setColor(Theme.color("muted"));
            FontMetrics metrics = graphics.getFontMetrics();
            BasicGraphicsUtils.drawString(this, (Graphics2D) graphics, hint, getWidth() - 10f - metrics.stringWidth(hint),
                    (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2f);
        }
    }
}
