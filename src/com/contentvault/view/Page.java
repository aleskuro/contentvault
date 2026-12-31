package com.contentvault.view;

/** The pages in the sidebar, from top to bottom. */
public enum Page {
    HOME("Home", "house"),
    DASHBOARD("Dashboard", "layout-dashboard"),
    CAPTURE("Quick Capture", "zap"),
    INBOX("Idea Inbox", "inbox"),
    IDEAS("All Ideas", "lightbulb"),
    COLLECTIONS("Collections", "layers"),
    LIBRARY("Content Library", "library"),
    RESEARCH("Research Vault", "flask-conical"),
    CALENDAR("Content Calendar", "calendar-days"),
    ARCHIVE("Archive", "archive"),
    TRASH("Trash", "trash-2"),
    SETTINGS("Settings", "settings");

    private final String title;
    private final String icon;

    Page(String title, String icon) {
        this.title = title;
        this.icon = icon;
    }

    public String getTitle() { return title; }

    public String getIcon() { return icon; }

    /** Pages for finding things again sit below the others. */
    public boolean isSecondary() { return ordinal() >= ARCHIVE.ordinal(); }
}
