package com.contentvault.view.theme;

import java.awt.Color;
import java.awt.Font;

import javax.swing.UIManager;

import com.contentvault.model.IdeaStatus;
import com.contentvault.model.LabelColor;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;
import com.formdev.flatlaf.util.FontUtils;

/**
 * Colours and fonts for the whole program. The colours are listed in the
 * .properties files next to this class, one file for light and one for dark.
 */
public final class Theme {

    /** The size of normal text. */
    public static final float BODY = 13;
    public static final float SMALL = 12;
    public static final float TINY = 11;

    /** The name of the saved setting, and its two values. */
    public static final String SETTING = "theme";
    public static final String LIGHT = "light";
    public static final String DARK = "dark";

    private Theme() {
    }

    /** Turns on FlatLaf with our colours. Call before creating any window. */
    public static void install(boolean dark) {
        FlatInterFont.install();
        FlatLaf.setPreferredFontFamily(FlatInterFont.FAMILY);
        FlatLaf.setPreferredLightFontFamily(FlatInterFont.FAMILY_LIGHT);
        FlatLaf.setPreferredSemiboldFontFamily(FlatInterFont.FAMILY_SEMIBOLD);
        FlatLaf.registerCustomDefaultsSource("com.contentvault.view.theme");
        if (dark) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
    }

    public static boolean isDark() {
        return FlatLaf.isLafDark();
    }

    /** One of our own colours, for example "muted" or "accentSoft". */
    public static Color color(String name) {
        return UIManager.getColor("Vault." + name);
    }

    public static Color color(IdeaStatus status) {
        return color(status.name());
    }

    /** A label colour. Lighter in dark mode, where the normal shade would be hard to see. */
    public static Color color(LabelColor label) {
        Color color = new Color(label.getRgb());
        return isDark() ? mix(color, Color.WHITE, 0.3) : color;
    }

    /** Blends two colours. A share of 0 gives the first and 1 the second. */
    public static Color mix(Color first, Color second, double share) {
        return new Color(
                (int) Math.round(first.getRed() + (second.getRed() - first.getRed()) * share),
                (int) Math.round(first.getGreen() + (second.getGreen() - first.getGreen()) * share),
                (int) Math.round(first.getBlue() + (second.getBlue() - first.getBlue()) * share));
    }

    /** The same colour, partly see-through. */
    public static Color fade(Color color, double opacity) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(opacity * 255));
    }

    // These fonts fall back to others for characters Inter does not have, such as emoji.

    public static Font font(float size) {
        return FontUtils.getCompositeFont(FlatInterFont.FAMILY, Font.PLAIN, 13).deriveFont(size);
    }

    public static Font semibold(float size) {
        return FontUtils.getCompositeFont(FlatInterFont.FAMILY_SEMIBOLD, Font.PLAIN, 13).deriveFont(size);
    }
}
