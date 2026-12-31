package com.contentvault.model;

/** Everything the content library can hold. */
public enum ResourceType implements Choice {
    SCRIPT("Script", "Scripts", Form.TEXT, "scroll-text"),
    HOOK("Hook", "Hooks", Form.TEXT, "zap"),
    CAPTION("Caption", "Captions", Form.TEXT, "message-square"),
    HEADLINE("Headline", "Headlines", Form.TEXT, "heading"),
    SOCIAL_POST("Social post", "Social posts", Form.TEXT, "quote"),
    IMAGE("Image", "Images", Form.FILE, "image"),
    VIDEO("Video", "Videos", Form.FILE, "video"),
    AUDIO("Audio", "Audio", Form.FILE, "music"),
    PDF("PDF", "PDFs", Form.FILE, "file-text"),
    DOCUMENT("Document", "Documents", Form.FILE, "file"),
    URL("URL", "URLs", Form.LINK, "link"),
    SCREENSHOT("Screenshot", "Screenshots", Form.FILE, "monitor"),
    TEMPLATE("Template", "Templates", Form.TEXT, "layout-template");

    /** What a resource of this type is made of. */
    public enum Form { TEXT, FILE, LINK }

    private final String label;
    private final String plural;
    private final Form form;
    private final String icon;

    ResourceType(String label, String plural, Form form, String icon) {
        this.label = label;
        this.plural = plural;
        this.form = form;
        this.icon = icon;
    }

    @Override
    public String getLabel() { return label; }

    public String getPlural() { return plural; }

    public String getIcon() { return icon; }

    public boolean isText() { return form == Form.TEXT; }

    public boolean isFile() { return form == Form.FILE; }

    public boolean isLink() { return form == Form.LINK; }
}
