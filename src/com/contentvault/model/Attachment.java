package com.contentvault.model;

/** Details of a stored file. The file itself is in the data folder, not the database. */
public class Attachment extends BaseEntity {

    private String fileName = "";
    private String storedName = "";
    private long sizeBytes;

    /** The name the file had when it was added. */
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    /** Generated name on disk, so two files with the same name never clash. */
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }

    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }

    /** Lower-case extension with its dot, or an empty string. */
    public String getExtension() {
        int dot = fileName.lastIndexOf('.');
        return dot <= 0 ? "" : fileName.substring(dot).toLowerCase();
    }
}
