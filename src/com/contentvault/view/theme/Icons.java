package com.contentvault.view.theme;

import java.awt.Color;

import com.formdev.flatlaf.extras.FlatSVGIcon;

/** Loads the line icons in view/icons. They are vector files, so they stay sharp at any size. */
public final class Icons {

    private static final String FOLDER = "com/contentvault/view/icons/";

    private Icons() {
    }

    /** An icon in the text colour of the component that shows it. */
    public static FlatSVGIcon get(String name, int size) {
        FlatSVGIcon icon = new FlatSVGIcon(FOLDER + name + ".svg", size, size);
        icon.setColorFilter(new FlatSVGIcon.ColorFilter(
                (component, color) -> component == null ? Theme.color("secondary") : component.getForeground()));
        return icon;
    }

    /** A 16 pixel icon in the text colour of its component. */
    public static FlatSVGIcon get(String name) {
        return get(name, 16);
    }

    public static FlatSVGIcon get(String name, int size, Color fixedColor) {
        FlatSVGIcon icon = new FlatSVGIcon(FOLDER + name + ".svg", size, size);
        icon.setColorFilter(new FlatSVGIcon.ColorFilter(color -> fixedColor));
        return icon;
    }

    /** The program's own icon, in its own colours. */
    public static FlatSVGIcon logo(int size) {
        return new FlatSVGIcon(FOLDER + "logo.svg", size, size);
    }
}
