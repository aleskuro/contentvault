package com.contentvault.view.component;

import java.awt.RenderingHints;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.UIManager;

import com.contentvault.view.theme.Theme;

/** Creates labels in the text styles the program uses. */
public final class Texts {

    private Texts() {
    }

    /**
     * Shows text exactly as typed. Without this, Swing would treat a title that
     * starts with an html tag as a web page.
     */
    public static <T extends JComponent> T plain(T component) {
        component.putClientProperty("html.disable", Boolean.TRUE);
        return component;
    }

    /** The same for a tooltip, which has no such switch. A leading space is enough to keep it plain. */
    public static String tip(String text) {
        return text.startsWith("<") ? " " + text : text;
    }

    /** Gives a component that draws its own text the same smooth letters as a label. */
    public static void smooth(JComponent component) {
        component.putClientProperty(RenderingHints.KEY_TEXT_ANTIALIASING, UIManager.get(RenderingHints.KEY_TEXT_ANTIALIASING));
        component.putClientProperty(RenderingHints.KEY_TEXT_LCD_CONTRAST, UIManager.get(RenderingHints.KEY_TEXT_LCD_CONTRAST));
    }

    private static JLabel label(String text, java.awt.Font font, String color) {
        JLabel label = plain(new JLabel());
        label.setText(text);
        label.setFont(font);
        label.setForeground(Theme.color(color));
        return label;
    }

    /** The name of a page. */
    public static JLabel title(String text) {
        return label(text, Theme.semibold(20), "text");
    }

    /** The name of a section on a page. */
    public static JLabel heading(String text) {
        return label(text, Theme.semibold(14), "text");
    }

    public static JLabel strong(String text) {
        return label(text, Theme.semibold(Theme.BODY), "text");
    }

    public static JLabel body(String text) {
        return label(text, Theme.font(Theme.BODY), "text");
    }

    public static JLabel secondary(String text) {
        return label(text, Theme.font(Theme.BODY), "secondary");
    }

    public static JLabel muted(String text) {
        return label(text, Theme.font(Theme.SMALL), "muted");
    }

    /** The name above or beside a form field. */
    public static JLabel field(String text) {
        return label(text, Theme.font(Theme.SMALL), "secondary");
    }

    public static JLabel error(String text) {
        return label(text, Theme.font(Theme.SMALL), "danger");
    }

    public static JLabel withIcon(JLabel label, Icon icon) {
        label.setIcon(icon);
        label.setIconTextGap(6);
        return label;
    }
}
