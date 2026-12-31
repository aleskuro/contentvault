package com.contentvault.data;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import com.contentvault.model.Attachment;
import com.contentvault.model.BaseEntity;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.ResearchType;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Tag;

/** Stores library resources, research records and details of their files. */
public class LibraryDao {

    private static final String[] RESOURCE_COLUMNS = {"type", "title", "description", "body", "url", "created_at",
        "updated_at", "archived_at", "deleted_at", "workspace_id", "created_by"};
    private static final String[] RESEARCH_COLUMNS = {"type", "title", "description", "url", "source", "published_on",
        "notes", "key_findings", "created_at", "updated_at", "archived_at", "deleted_at", "workspace_id", "created_by"};
    /** The last two columns are set once and never change. */
    private static final int FIXED_COLUMNS = 2;

    private final Database database;

    public LibraryDao(Database database) {
        this.database = database;
    }

    private static Attachment readAttachment(ResultSet row) throws SQLException {
        Attachment file = Rows.identity(new Attachment(), row);
        file.setFileName(row.getString("file_name"));
        file.setStoredName(row.getString("stored_name"));
        file.setSizeBytes(row.getLong("size_bytes"));
        return file;
    }

    public List<Resource> findResources(int workspaceId) {
        return database.query("SELECT * FROM resources WHERE workspace_id = ? ORDER BY id", row -> {
            Resource resource = Rows.identity(new Resource(), row);
            resource.setType(Rows.choice(row, "type", ResourceType.class));
            resource.setTitle(row.getString("title"));
            resource.setDescription(row.getString("description"));
            resource.setBody(row.getString("body"));
            resource.setUrl(row.getString("url"));
            resource.setArchivedAt(Rows.dateTime(row, "archived_at"));
            resource.setDeletedAt(Rows.dateTime(row, "deleted_at"));
            return resource;
        }, workspaceId);
    }

    public List<ResearchRecord> findResearch(int workspaceId) {
        return database.query("SELECT * FROM research_records WHERE workspace_id = ? ORDER BY id", row -> {
            ResearchRecord record = Rows.identity(new ResearchRecord(), row);
            record.setType(Rows.choice(row, "type", ResearchType.class));
            record.setTitle(row.getString("title"));
            record.setDescription(row.getString("description"));
            record.setUrl(row.getString("url"));
            record.setSource(row.getString("source"));
            record.setPublishedOn(Rows.date(row, "published_on"));
            record.setNotes(row.getString("notes"));
            record.setKeyFindings(Rows.lines(row, "key_findings"));
            record.setArchivedAt(Rows.dateTime(row, "archived_at"));
            record.setDeletedAt(Rows.dateTime(row, "deleted_at"));
            return record;
        }, workspaceId);
    }

    /** Gives each resource and research record its files. */
    public void loadAttachments(int workspaceId, Map<Integer, Resource> resources, Map<Integer, ResearchRecord> research) {
        database.query("SELECT * FROM attachments WHERE workspace_id = ? ORDER BY id", row -> {
            Attachment file = readAttachment(row);
            Resource resource = resources.get(row.getInt("resource_id"));
            ResearchRecord record = research.get(row.getInt("research_id"));
            if (resource != null) {
                resource.setFile(file);
            } else if (record != null) {
                record.getAttachments().add(file);
            }
            return file;
        }, workspaceId);
    }

    private static Object[] values(Resource resource, int workspaceId, int userId) {
        return new Object[] {resource.getType(), resource.getTitle(), resource.getDescription(), resource.getBody(),
            resource.getUrl(), resource.getCreatedAt(), resource.getUpdatedAt(), resource.getArchivedAt(),
            resource.getDeletedAt(), workspaceId, userId};
    }

    private static Object[] values(ResearchRecord record, int workspaceId, int userId) {
        return new Object[] {record.getType(), record.getTitle(), record.getDescription(), record.getUrl(),
            record.getSource(), record.getPublishedOn(), record.getNotes(), Rows.joinLines(record.getKeyFindings()),
            record.getCreatedAt(), record.getUpdatedAt(), record.getArchivedAt(), record.getDeletedAt(), workspaceId, userId};
    }

    public void insert(Resource resource, int workspaceId, int userId) {
        resource.setId(database.insert("resources", RESOURCE_COLUMNS, values(resource, workspaceId, userId)));
        saveTags("resource_tags", "resource_id", resource, resource.getTags());
    }

    public void update(Resource resource) {
        updateRow("resources", RESOURCE_COLUMNS, resource, values(resource, 0, 0));
        saveTags("resource_tags", "resource_id", resource, resource.getTags());
    }

    public void insert(ResearchRecord record, int workspaceId, int userId) {
        record.setId(database.insert("research_records", RESEARCH_COLUMNS, values(record, workspaceId, userId)));
        saveTags("research_tags", "research_id", record, record.getTags());
    }

    public void update(ResearchRecord record) {
        updateRow("research_records", RESEARCH_COLUMNS, record, values(record, 0, 0));
        saveTags("research_tags", "research_id", record, record.getTags());
    }

    private void updateRow(String table, String[] allColumns, BaseEntity entity, Object[] allValues) {
        int changeable = allColumns.length - FIXED_COLUMNS;
        database.updateById(table, java.util.Arrays.copyOf(allColumns, changeable), entity.getId(),
                java.util.Arrays.copyOf(allValues, changeable));
    }

    private void saveTags(String table, String ownerColumn, BaseEntity owner, List<Tag> tags) {
        database.update("DELETE FROM " + table + " WHERE " + ownerColumn + " = ?", owner.getId());
        for (Tag tag : tags) {
            database.update("INSERT INTO " + table + " (" + ownerColumn + ", tag_id) VALUES (?, ?)", owner.getId(), tag.getId());
        }
    }

    public void delete(Resource resource) {
        database.deleteById("resources", resource.getId());
    }

    public void delete(ResearchRecord record) {
        database.deleteById("research_records", record.getId());
    }

    /** Saves details of a file that belongs to a resource or to a research record. */
    public void insertAttachment(Attachment file, int workspaceId, Resource resource, ResearchRecord record) {
        file.setId(database.insert("attachments", new String[] {"workspace_id", "resource_id", "research_id", "file_name",
            "stored_name", "size_bytes", "created_at", "updated_at"}, workspaceId, resource == null ? null : resource.getId(),
                record == null ? null : record.getId(), file.getFileName(), file.getStoredName(), file.getSizeBytes(),
                file.getCreatedAt(), file.getUpdatedAt()));
    }

    public void renameAttachment(Attachment file) {
        database.updateById("attachments", new String[] {"file_name", "updated_at"}, file.getId(), file.getFileName(), file.getUpdatedAt());
    }

    public void deleteAttachment(Attachment file) {
        database.deleteById("attachments", file.getId());
    }
}
