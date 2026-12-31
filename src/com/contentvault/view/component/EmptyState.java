package com.contentvault.view.component;

import java.awt.GridBagLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** What an empty list shows: why it is empty and what to do next. */
public class EmptyState extends JPanel {

    private static final long serialVersionUID = 1L;

    public EmptyState(String icon, String title, String text, JButton... actions) {
        super(new GridBagLayout());
        setOpaque(false);
        Panels.pad(this, 48, 24, 48, 24);
        JLabel picture = new JLabel(Icons.get(icon, 26, Theme.color("placeholder")), SwingConstants.CENTER);
        JLabel heading = Texts.heading(title);
        heading.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel content = Panels.column(8, picture, heading);
        for (String line : text.split("\n")) {
            JLabel label = Texts.muted(line);
            label.setFont(Theme.font(Theme.BODY));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            content.add(label);
        }
        if (actions.length > 0) {
            JPanel buttons = new JPanel();
            buttons.setOpaque(false);
            for (JButton action : actions) {
                buttons.add(action);
            }
            content.add(buttons);
        }
        add(content);
    }
}
