package com.contentvault.model;

/** Where the content will be published. */
public enum Platform implements Choice {
    YOUTUBE("YouTube", "YT", 5000),
    INSTAGRAM("Instagram", "IG", 2200),
    TIKTOK("TikTok", "TT", 2200),
    LINKEDIN("LinkedIn", "in", 3000),
    X("X", "X", 280),
    FACEBOOK("Facebook", "FB", 0),
    THREADS("Threads", "Th", 500),
    PINTEREST("Pinterest", "Pi", 500),
    BLOG("Blog", "Bl", 0),
    NEWSLETTER("Newsletter", "NL", 0),
    PODCAST("Podcast", "Po", 0),
    WEBSITE("Website", "We", 0),
    OTHER("Other", "··", 0);

    private final String label;
    private final String code;
    private final int captionLimit;

    Platform(String label, String code, int captionLimit) {
        this.label = label;
        this.code = code;
        this.captionLimit = captionLimit;
    }

    @Override
    public String getLabel() { return label; }

    /** Two letters drawn on the platform badge. */
    public String getCode() { return code; }

    /** Longest caption the platform accepts, or 0 when there is no practical limit. */
    public int getCaptionLimit() { return captionLimit; }
}
