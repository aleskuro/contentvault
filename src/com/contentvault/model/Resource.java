package com.contentvault.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Something in the content library: written text, a file or a link. */
public class Resource extends VaultItem {

    private ResourceType type = ResourceType.DOCUMENT;
    private String body = "";
    private String url = "";
    private Attachment file;
    private LocalDateTime archivedAt;

    public Resource() {
    }

    public Resource(Resource other) {
        setId(other.getId());
        copyStateFrom(other);
    }

    public final void copyStateFrom(Resource other) {
        copyItemStateFrom(other);
        type = other.type;
        body = other.body;
        url = other.url;
        file = other.file;
        archivedAt = other.archivedAt;
    }

    @Override
    public VaultItem snapshot() { return new Resource(this); }

    @Override
    public void restoreFrom(VaultItem snapshot) { copyStateFrom((Resource) snapshot); }

    @Override
    public ItemKind getKind() { return ItemKind.RESOURCE; }

    @Override
    public String getTypeLabel() { return type.getLabel(); }

    @Override
    public boolean isArchived() { return archivedAt != null; }

    @Override
    public List<SearchField> getSearchFields() {
        List<SearchField> fields = new ArrayList<>();
        fields.add(new SearchField("Description", getDescription()));
        fields.add(new SearchField(type.isText() ? type.getLabel() : "Content", body));
        fields.add(new SearchField("Link", url));
        fields.add(new SearchField("File name", file == null ? "" : file.getFileName()));
        fields.add(new SearchField("Tags", tagNames(getTags())));
        return fields;
    }

    public ResourceType getType() { return type; }
    public void setType(ResourceType type) { this.type = type; }

    /** Written content for scripts, hooks, captions and other text types. */
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public Attachment getFile() { return file; }
    public void setFile(Attachment file) { this.file = file; }

    public LocalDateTime getArchivedAt() { return archivedAt; }
    public void setArchivedAt(LocalDateTime archivedAt) { this.archivedAt = archivedAt; }
}
