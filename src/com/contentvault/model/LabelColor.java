package com.contentvault.model;

/** Colours people can give to categories, tags, pillars, collections and campaigns. */
public enum LabelColor implements Choice {
    SLATE("Slate", 0x64748B),
    RED("Red", 0xD14343),
    ORANGE("Orange", 0xD9730D),
    AMBER("Amber", 0xB7860B),
    LIME("Lime", 0x6B8E1F),
    GREEN("Green", 0x2E8B57),
    TEAL("Teal", 0x0D8F86),
    SKY("Sky", 0x2187B8),
    BLUE("Blue", 0x3565D6),
    VIOLET("Violet", 0x7A58CF),
    PINK("Pink", 0xC2478C),
    BROWN("Brown", 0x8B6447);

    private final String label;
    private final int rgb;

    LabelColor(String label, int rgb) {
        this.label = label;
        this.rgb = rgb;
    }

    @Override
    public String getLabel() { return label; }

    public int getRgb() { return rgb; }
}
