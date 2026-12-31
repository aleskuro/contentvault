package com.contentvault.data;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.IntFunction;

import com.contentvault.model.ActivityLog;
import com.contentvault.model.CalendarEntry;
import com.contentvault.model.EntryType;
import com.contentvault.model.Idea;
import com.contentvault.model.Platform;
import com.contentvault.model.SavedView;

/** Stores calendar entries, activity history and saved views. */
public class PlanningDao {

    private static final String[] ENTRY_COLUMNS = {"idea_id", "title", "type", "date", "time", "platform", "notes",
        "completed", "updated_at", "created_at", "workspace_id"};

    private final Database database;

    public PlanningDao(Database database) {
        this.database = database;
    }

    public List<CalendarEntry> findEntries(int workspaceId, IntFunction<Idea> ideas) {
        return database.query("SELECT * FROM calendar_entries WHERE workspace_id = ? ORDER BY date, time", row -> {
            CalendarEntry entry = Rows.identity(new CalendarEntry(), row);
            entry.setIdea(ideas.apply(row.getInt("idea_id")));
            entry.setTitle(row.getString("title"));
            entry.setType(Rows.choice(row, "type", EntryType.class));
            entry.setDate(Rows.date(row, "date"));
            entry.setTime(Rows.time(row, "time"));
            entry.setPlatform(Rows.choice(row, "platform", Platform.class));
            entry.setNotes(row.getString("notes"));
            entry.setCompleted(row.getBoolean("completed"));
            return entry;
        }, workspaceId);
    }

    private static Object[] values(CalendarEntry entry, int workspaceId) {
        return new Object[] {entry.getIdea() == null ? null : entry.getIdea().getId(), entry.getTitle(), entry.getType(),
            entry.getDate(), entry.getTime(), entry.getPlatform(), entry.getNotes(), entry.isCompleted(),
            entry.getUpdatedAt(), entry.getCreatedAt(), workspaceId};
    }

    public void insert(CalendarEntry entry, int workspaceId) {
        entry.setId(database.insert("calendar_entries", ENTRY_COLUMNS, values(entry, workspaceId)));
    }

    public void update(CalendarEntry entry) {
        int changeable = ENTRY_COLUMNS.length - 2;
        database.updateById("calendar_entries", java.util.Arrays.copyOf(ENTRY_COLUMNS, changeable), entry.getId(),
                java.util.Arrays.copyOf(values(entry, 0), changeable));
    }

    public void delete(CalendarEntry entry) {
        database.deleteById("calendar_entries", entry.getId());
    }

    private static ActivityLog readActivity(ResultSet row) throws SQLException {
        ActivityLog log = Rows.identity(new ActivityLog(), row);
        log.setEntityType(row.getString("entity_type"));
        log.setEntityId(row.getInt("entity_id"));
        log.setEntityTitle(row.getString("entity_title"));
        log.setAction(row.getString("action"));
        log.setDetails(row.getString("details"));
        String actor = row.getString("actor_name");
        log.setActorName(actor == null ? "Someone" : actor);
        return log;
    }

    private static final String SELECT_ACTIVITY =
            "SELECT a.*, u.name AS actor_name FROM activity_logs a LEFT JOIN users u ON u.id = a.actor_id ";

    /** The latest entries, newest first. */
    public List<ActivityLog> findRecentActivity(int workspaceId, int limit) {
        return database.query(SELECT_ACTIVITY + "WHERE a.workspace_id = ? ORDER BY a.updated_at DESC, a.id DESC LIMIT ?",
                PlanningDao::readActivity, workspaceId, limit);
    }

    public List<ActivityLog> findActivity(int workspaceId, String entityType, int entityId) {
        return database.query(SELECT_ACTIVITY + "WHERE a.workspace_id = ? AND a.entity_type = ? AND a.entity_id = ? "
                + "ORDER BY a.updated_at DESC, a.id DESC", PlanningDao::readActivity, workspaceId, entityType, entityId);
    }

    public void insert(ActivityLog log, int workspaceId, int userId) {
        log.setId(database.insert("activity_logs", new String[] {"workspace_id", "actor_id", "entity_type", "entity_id",
            "entity_title", "action", "details", "created_at", "updated_at"}, workspaceId, userId, log.getEntityType(),
                log.getEntityId(), log.getEntityTitle(), log.getAction(), log.getDetails(), log.getCreatedAt(), log.getUpdatedAt()));
    }

    /** Moves an entry's time forward when the same kind of edit continues. */
    public void continueActivity(ActivityLog log, String title, LocalDateTime time) {
        database.updateById("activity_logs", new String[] {"entity_title", "updated_at"}, log.getId(), title, time);
    }

    public List<SavedView> findSavedViews(int workspaceId, int userId) {
        return database.query("SELECT * FROM saved_views WHERE workspace_id = ? AND user_id = ? ORDER BY name", row -> {
            SavedView view = Rows.identity(new SavedView(), row);
            view.setScope(Rows.choice(row, "scope", SavedView.Scope.class));
            view.setName(row.getString("name"));
            view.setQuery(row.getString("query"));
            return view;
        }, workspaceId, userId);
    }

    public void insert(SavedView view, int workspaceId, int userId) {
        view.setId(database.insert("saved_views", new String[] {"workspace_id", "user_id", "scope", "name", "query",
            "created_at", "updated_at"}, workspaceId, userId, view.getScope(), view.getName(), view.getQuery(),
                view.getCreatedAt(), view.getUpdatedAt()));
    }

    public void delete(SavedView view) {
        database.deleteById("saved_views", view.getId());
    }
}
