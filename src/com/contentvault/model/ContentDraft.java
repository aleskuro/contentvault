package com.contentvault.model;

/** A saved version of an idea's script, outline, caption or hook. */
public class ContentDraft extends BaseEntity {

    private int ideaId;
    private DraftField field = DraftField.SCRIPT;
    private String label = "";
    private String body = "";

    public int getIdeaId() { return ideaId; }
    public void setIdeaId(int ideaId) { this.ideaId = ideaId; }

    public DraftField getField() { return field; }
    public void setField(DraftField field) { this.field = field; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
}
