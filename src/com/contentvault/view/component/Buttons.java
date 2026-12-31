package com.contentvault.view.component;

import java.awt.Cursor;

import javax.swing.Icon;
import javax.swing.JButton;

import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;
import com.formdev.flatlaf.FlatClientProperties;

/** Creates buttons in the styles the program uses. */
public final class Buttons {

    private Buttons() {
    }

    private static JButton button(String text, Icon icon, Runnable action) {
        JButton button = Texts.plain(new JButton());
        button.setText(text);
        button.setIcon(icon);
        button.addActionListener(event -> action.run());
        return button;
    }

    /** The main action of a page. Use at most one at a time. */
    public static JButton primary(String text, String icon, Runnable action) {
        JButton button = button(text, icon == null ? null : Icons.get(icon), action);
        button.putClientProperty(FlatClientProperties.STYLE_CLASS, "primary");
        return button;
    }

    public static JButton secondary(String text, String icon, Runnable action) {
        return button(text, icon == null ? null : Icons.get(icon), action);
    }

    /** Red text, for actions that cannot be taken back. */
    public static JButton danger(String text, String icon, Runnable action) {
        JButton button = secondary(text, icon, action);
        button.putClientProperty(FlatClientProperties.STYLE_CLASS, "danger");
        return button;
    }

    /** No border until the mouse is over it. */
    public static JButton quiet(String text, String icon, Runnable action) {
        JButton button = secondary(text, icon, action);
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_TOOLBAR_BUTTON);
        button.setForeground(Theme.color("secondary"));
        return button;
    }

    /** Only an icon. The description becomes the tooltip and is read out by screen readers. */
    public static JButton icon(String icon, String description, Runnable action) {
        JButton button = quiet(null, icon, action);
        button.setToolTipText(description);
        button.getAccessibleContext().setAccessibleName(description);
        return button;
    }

    /** Looks like a link inside text. */
    public static JButton link(String text, Runnable action) {
        JButton button = button(text, null, action);
        button.setBorder(null);
        button.setContentAreaFilled(false);
        button.setForeground(Theme.color("accent"));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
