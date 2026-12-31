package com.contentvault.view.screen;

import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.settings.SettingsPanel;

/** The account, the workspace, labels, templates, the theme and exports. */
public class SettingsScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final SettingsPanel settings;

    public SettingsScreen(MainFrame window) {
        super(window, "Settings");
        settings = new SettingsPanel(window);
        setContent(settings);
    }

    @Override
    protected void update() { settings.refresh(); }
}
