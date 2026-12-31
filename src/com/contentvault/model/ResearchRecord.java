package com.contentvault.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A source worth keeping, with what was learned from it. */
public class ResearchRecord extends VaultItem {

    private ResearchType type = ResearchType.ARTICLE;
    private String url = "";
    private String source = "";
    private LocalDate publishedOn;
    private String notes = "";
    private final List<String> keyFindings = new ArrayList<>();
    private final List<Attachment> attachments = new ArrayList<>();
    private LocalDateTime archivedAt;

    public ResearchRecord() {
    }

    public ResearchRecord(ResearchRecord other) {
        setId(other.getId());
        copyStateFrom(other);
    }

    public final void copyStateFrom(ResearchRecord other) {
        copyItemStateFrom(other);
        type = other.type;
        url = other.url;
        source = other.source;
        publishedOn = other.publishedOn;
        notes = other.notes;
        setKeyFindings(other.keyFindings);
        replace(attachments, other.attachments);
        archivedAt = other.archivedAt;
    }

    @Override
    public VaultItem snapshot() { return new ResearchRecord(this); }

    @Override
    public void restoreFrom(VaultItem snapshot) { copyStateFrom((ResearchRecord) snapshot); }

    @Override
    public ItemKind getKind() { return ItemKind.RESEARCH; }

    @Override
    public String getTypeLabel() { return type.getLabel(); }

    @Override
    public boolean isArchived() { return archivedAt != null; }

    @Override
    public List<SearchField> getSearchFields() {
        List<SearchField> fields = new ArrayList<>();
        fields.add(new SearchField("Description", getDescription()));
        fields.add(new SearchField("Key findings", String.join("\n", keyFindings)));
        fields.add(new SearchField("Notes", notes));
        fields.add(new SearchField("Source", source));
        fields.add(new SearchField("Link", url));
        fields.add(new SearchField("Tags", tagNames(getTags())));
        return fields;
    }

    public ResearchType getType() { return type; }
    public void setType(ResearchType type) { this.type = type; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public LocalDate getPublishedOn() { return publishedOn; }
    public void setPublishedOn(LocalDate publishedOn) { this.publishedOn = publishedOn; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public List<String> getKeyFindings() { return keyFindings; }
    public void setKeyFindings(List<String> findings) { replace(keyFindings, findings); }

    public List<Attachment> getAttachments() { return attachments; }

    public LocalDateTime getArchivedAt() { return archivedAt; }
    public void setArchivedAt(LocalDateTime archivedAt) { this.archivedAt = archivedAt; }
}
