package com.contentvault.view.settings;

import java.awt.Component;

import javax.swing.JPanel;

import com.contentvault.controller.AppContext;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;

/** One part of the settings page. */
abstract class SettingsSection extends JPanel {

    private static final long serialVersionUID = 1L;

    protected final transient MainFrame window;
    protected final transient AppContext app;

    /** @param hint one line below the title, or null */
    protected SettingsSection(MainFrame window, String title, String hint, Component... content) {
        super(new ColumnLayout(20));
        this.window = window;
        this.app = window.getApp();
        setOpaque(false);
        JPanel heading = Panels.column(3, Texts.heading(title));
        if (hint != null) {
            heading.add(WrappedText.muted(hint));
        }
        add(heading);
        for (Component component : content) {
            add(component);
        }
    }

    protected boolean canEdit() { return window.canEdit(); }

    /** Shows the current data. */
    void refresh() { }
}
