package com.contentvault.view;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.controller.AppContext;
import com.contentvault.model.VaultModel;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.FocusKeeper;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Theme;

/** Parent of everything shown to the right of the sidebar: a bar with a title and buttons, and the content below. */
public abstract class Screen extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int HEADER_HEIGHT = 54;

    protected final transient MainFrame window;
    protected final transient AppContext app;

    private final JPanel header = new JPanel(new RowLayout(10));
    private final JButton backButton;
    private final JLabel title = Texts.strong("");
    private final JLabel note = Texts.muted("");
    private final JPanel actions = Panels.row(8);

    protected Screen(MainFrame window, String titleText) {
        super(new BorderLayout());
        this.window = window;
        this.app = window.getApp();
        setBackground(Theme.color("content"));
        title.setText(titleText);
        title.setFont(Theme.semibold(15));
        backButton = Buttons.icon("arrow-left", "Back (Alt+Left)", window::back);

        header.setOpaque(false);
        header.setPreferredSize(new Dimension(0, HEADER_HEIGHT));
        header.add(backButton);
        header.add(title);
        header.add(note, RowLayout.GROW);
        header.add(actions);
        Panels.pad(header, 0, 24, 0, 20);
        Panels.line(header, 0, 0, 1, 0);
        add(header, BorderLayout.NORTH);
        setBackVisible(false);
    }

    /** Shows the current data. Runs when the screen opens and after every change to the data. */
    public final void refresh() {
        FocusKeeper.keep(this, this::update);
    }

    /** Reads the data again and fills the screen with it. */
    protected abstract void update();

    /** Runs before another screen takes over or the program closes. Saves what is still being typed. */
    public void leave() { }

    /** Moves the cursor to the search box of this page, if it has one. */
    public void focusSearch() { window.openSearch(""); }

    /** Whether what this screen shows still exists. If not, the window goes back. */
    public boolean isValidTarget() { return true; }

    void setBackVisible(boolean visible) {
        backButton.setVisible(visible);
    }

    protected void setTitle(String text) { title.setText(text); }

    public String getTitle() { return title.getText(); }

    /** Small text after the title, such as a number of items. */
    protected void setNote(String text) { note.setText(text); }

    protected void addAction(JComponent component) { actions.add(component); }

    protected void setContent(JComponent content) { add(content, BorderLayout.CENTER); }

    protected VaultModel model() { return app.getModel(); }

    /** Whether this person may change things in the open workspace. */
    protected boolean canEdit() { return window.canEdit(); }
}
