package com.contentvault.view.settings;

import com.contentvault.view.MainFrame;
import com.contentvault.view.Page;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Switcher;
import com.contentvault.view.theme.Theme;

/** Light or dark. */
class AppearanceSection extends SettingsSection {

    private static final long serialVersionUID = 1L;

    AppearanceSection(MainFrame window) {
        super(window, "Appearance", "Applies to everyone who uses Content Vault on this computer.");
        Switcher<Boolean> theme = new Switcher<>(this::choose);
        theme.add(false, "Light", "sun").add(true, "Dark", "moon");
        theme.setValue(Theme.isDark());
        add(Panels.wrap(0, theme));
    }

    /** Every colour changes, so the window is built again. */
    private void choose(boolean dark) {
        if (dark == Theme.isDark()) {
            return;
        }
        app.saveSetting(Theme.SETTING, dark ? Theme.DARK : Theme.LIGHT);
        Theme.install(dark);
        window.rebuild(Page.SETTINGS);
    }
}
