package com.contentvault.model;

/** The shape the finished content takes. */
public enum ContentFormat implements Choice {
    SHORT_VIDEO("Short video"),
    LONG_VIDEO("Long video"),
    CAROUSEL("Carousel"),
    IMAGE_POST("Image post"),
    TEXT_POST("Text post"),
    THREAD("Thread"),
    STORY("Story"),
    LIVE_STREAM("Live stream"),
    ARTICLE("Article"),
    NEWSLETTER_ISSUE("Newsletter issue"),
    PODCAST_EPISODE("Podcast episode"),
    WEBINAR("Webinar"),
    CASE_STUDY("Case study"),
    INFOGRAPHIC("Infographic"),
    OTHER("Other");

    private final String label;

    ContentFormat(String label) {
        this.label = label;
    }

    @Override
    public String getLabel() { return label; }
}
