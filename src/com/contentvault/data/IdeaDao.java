package com.contentvault.data;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.IntFunction;

import com.contentvault.model.BaseEntity;
import com.contentvault.model.Category;
import com.contentvault.model.ContentDraft;
import com.contentvault.model.ContentFormat;
import com.contentvault.model.DraftField;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaLink;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.IdeaTemplate;
import com.contentvault.model.Objective;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;

/** Stores ideas, their links, their saved versions and idea templates. */
public class IdeaDao {

    private static final String[] COLUMNS = {
        "title", "description", "status", "previous_status", "priority", "position", "category_id", "platform", "format",
        "objective", "target_audience", "core_message", "audience_problem", "angle", "hook", "alternative_hooks",
        "talking_points", "outline", "script", "caption", "call_to_action", "notes", "effort_hours", "due_date",
        "publish_date", "publish_time", "published_at", "created_at", "updated_at", "deleted_at", "number",
        "workspace_id", "created_by"};
    /** The last three columns are set once and never change. */
    private static final int FIXED_COLUMNS = 3;

    private static final String[] TEMPLATE_COLUMNS = {
        "name", "description", "priority", "category_id", "platform", "format", "objective", "idea_description",
        "target_audience", "core_message", "audience_problem", "angle", "hook", "alternative_hooks", "talking_points",
        "outline", "script", "caption", "call_to_action", "notes", "effort_hours", "updated_at", "created_at", "workspace_id"};

    private final Database database;

    public IdeaDao(Database database) {
        this.database = database;
    }

    /** Reads the fields that ideas and templates have in common. */
    private static void readContent(Idea idea, ResultSet row, IntFunction<Category> categories) throws SQLException {
        idea.setPriority(Rows.choice(row, "priority", Priority.class));
        idea.setCategory(categories.apply(row.getInt("category_id")));
        idea.setPlatform(Rows.choice(row, "platform", Platform.class));
        idea.setFormat(Rows.choice(row, "format", ContentFormat.class));
        idea.setObjective(Rows.choice(row, "objective", Objective.class));
        idea.setTargetAudience(row.getString("target_audience"));
        idea.setCoreMessage(row.getString("core_message"));
        idea.setAudienceProblem(row.getString("audience_problem"));
        idea.setAngle(row.getString("angle"));
        idea.setHook(row.getString("hook"));
        idea.setAlternativeHooks(Rows.lines(row, "alternative_hooks"));
        idea.setTalkingPoints(Rows.lines(row, "talking_points"));
        idea.setOutline(row.getString("outline"));
        idea.setScript(row.getString("script"));
        idea.setCaption(row.getString("caption"));
        idea.setCallToAction(row.getString("call_to_action"));
        idea.setNotes(row.getString("notes"));
        idea.setEffortHours(Rows.integer(row, "effort_hours"));
    }

    /** Ideas in ID order. Links to other records are filled in by {@link VaultLoader}. */
    public List<Idea> findAll(int workspaceId, IntFunction<Category> categories) {
        return database.query("SELECT * FROM ideas WHERE workspace_id = ? ORDER BY id", row -> {
            Idea idea = Rows.identity(new Idea(), row);
            idea.setNumber(row.getInt("number"));
            idea.setTitle(row.getString("title"));
            idea.setDescription(row.getString("description"));
            idea.setStatus(Rows.choice(row, "status", IdeaStatus.class));
            idea.setPreviousStatus(Rows.choice(row, "previous_status", IdeaStatus.class));
            idea.setPosition(row.getDouble("position"));
            readContent(idea, row, categories);
            idea.setDueDate(Rows.date(row, "due_date"));
            idea.setPublishDate(Rows.date(row, "publish_date"));
            idea.setPublishTime(Rows.time(row, "publish_time"));
            idea.setPublishedAt(Rows.dateTime(row, "published_at"));
            idea.setDeletedAt(Rows.dateTime(row, "deleted_at"));
            return idea;
        }, workspaceId);
    }

    private static Object[] values(Idea idea, int workspaceId, int userId) {
        return new Object[] {idea.getTitle(), idea.getDescription(), idea.getStatus(), idea.getPreviousStatus(),
            idea.getPriority(), idea.getPosition(), idOf(idea.getCategory()), idea.getPlatform(), idea.getFormat(),
            idea.getObjective(), idea.getTargetAudience(), idea.getCoreMessage(), idea.getAudienceProblem(), idea.getAngle(),
            idea.getHook(), Rows.joinLines(idea.getAlternativeHooks()), Rows.joinLines(idea.getTalkingPoints()),
            idea.getOutline(), idea.getScript(), idea.getCaption(), idea.getCallToAction(), idea.getNotes(),
            idea.getEffortHours(), idea.getDueDate(), idea.getPublishDate(), idea.getPublishTime(), idea.getPublishedAt(),
            idea.getCreatedAt(), idea.getUpdatedAt(), idea.getDeletedAt(), idea.getNumber(), workspaceId, userId};
    }

    private static Integer idOf(BaseEntity entity) {
        return entity == null ? null : entity.getId();
    }

    /** Takes the next idea number. Numbers are never used twice, even after a delete. */
    public int nextNumber(int workspaceId) {
        database.update("UPDATE workspaces SET idea_counter = idea_counter + 1 WHERE id = ?", workspaceId);
        return database.queryOne("SELECT idea_counter FROM workspaces WHERE id = ?", row -> row.getInt(1), workspaceId);
    }

    public void insert(Idea idea, int workspaceId, int userId) {
        idea.setId(database.insert("ideas", COLUMNS, values(idea, workspaceId, userId)));
        saveLinks(idea);
    }

    public void update(Idea idea) {
        String[] columns = java.util.Arrays.copyOf(COLUMNS, COLUMNS.length - FIXED_COLUMNS);
        Object[] values = java.util.Arrays.copyOf(values(idea, 0, 0), columns.length);
        database.updateById("ideas", columns, idea.getId(), values);
        saveLinks(idea);
    }

    /** Saves only the board position, for reordering inside a column. */
    public void updatePosition(Idea idea, double position) {
        database.update("UPDATE ideas SET position = ? WHERE id = ?", position, idea.getId());
    }

    public void delete(Idea idea) {
        database.deleteById("ideas", idea.getId());
    }

    private void saveLinks(Idea idea) {
        replaceLinks("idea_tags", "tag_id", idea, idea.getTags());
        replaceLinks("idea_pillars", "pillar_id", idea, idea.getPillars());
        replaceLinks("idea_topics", "topic_id", idea, idea.getTopics());
        replaceLinks("idea_campaigns", "campaign_id", idea, idea.getCampaigns());
        replaceLinks("idea_resources", "resource_id", idea, idea.getResources());
        replaceLinks("idea_research", "research_id", idea, idea.getResearch());
    }

    private void replaceLinks(String table, String column, Idea idea, List<? extends BaseEntity> targets) {
        database.update("DELETE FROM " + table + " WHERE idea_id = ?", idea.getId());
        for (BaseEntity target : targets) {
            database.update("INSERT INTO " + table + " (idea_id, " + column + ") VALUES (?, ?)", idea.getId(), target.getId());
        }
    }

    public void insertLink(IdeaLink link) {
        int a = link.first().getId();
        int b = link.second().getId();
        database.update("INSERT OR IGNORE INTO idea_links (first_id, second_id) VALUES (?, ?)", Math.min(a, b), Math.max(a, b));
    }

    public void deleteLink(IdeaLink link) {
        int a = link.first().getId();
        int b = link.second().getId();
        database.update("DELETE FROM idea_links WHERE first_id = ? AND second_id = ?", Math.min(a, b), Math.max(a, b));
    }

    public void recordView(int userId, Idea idea) {
        // Replacing the row gives it a new row number, which keeps the order when two views share a timestamp.
        database.update("INSERT OR REPLACE INTO recent_views (user_id, idea_id, viewed_at) VALUES (?, ?, ?)",
                userId, idea.getId(), LocalDateTime.now());
    }

    // Saved versions

    public List<ContentDraft> findDrafts(Idea idea) {
        return database.query("SELECT * FROM content_drafts WHERE idea_id = ? ORDER BY created_at DESC, id DESC", row -> {
            ContentDraft draft = Rows.identity(new ContentDraft(), row);
            draft.setIdeaId(row.getInt("idea_id"));
            draft.setField(Rows.choice(row, "field", DraftField.class));
            draft.setLabel(row.getString("label"));
            draft.setBody(row.getString("body"));
            return draft;
        }, idea.getId());
    }

    public void insertDraft(ContentDraft draft) {
        draft.setId(database.insert("content_drafts",
                new String[] {"idea_id", "field", "label", "body", "created_at", "updated_at"},
                draft.getIdeaId(), draft.getField(), draft.getLabel(), draft.getBody(), draft.getCreatedAt(), draft.getUpdatedAt()));
    }

    public void deleteDraft(ContentDraft draft) {
        database.deleteById("content_drafts", draft.getId());
    }

    // Templates

    public List<IdeaTemplate> findTemplates(int workspaceId, IntFunction<Category> categories) {
        return database.query("SELECT * FROM idea_templates WHERE workspace_id = ? ORDER BY name", row -> {
            IdeaTemplate template = Rows.identity(new IdeaTemplate(), row);
            template.setName(row.getString("name"));
            template.setDescription(row.getString("description"));
            template.getContent().setDescription(row.getString("idea_description"));
            readContent(template.getContent(), row, categories);
            return template;
        }, workspaceId);
    }

    private static Object[] templateValues(IdeaTemplate template, int workspaceId) {
        Idea content = template.getContent();
        return new Object[] {template.getName(), template.getDescription(), content.getPriority(), idOf(content.getCategory()),
            content.getPlatform(), content.getFormat(), content.getObjective(), content.getDescription(),
            content.getTargetAudience(), content.getCoreMessage(), content.getAudienceProblem(), content.getAngle(),
            content.getHook(), Rows.joinLines(content.getAlternativeHooks()), Rows.joinLines(content.getTalkingPoints()),
            content.getOutline(), content.getScript(), content.getCaption(), content.getCallToAction(), content.getNotes(),
            content.getEffortHours(), template.getUpdatedAt(), template.getCreatedAt(), workspaceId};
    }

    public void insertTemplate(IdeaTemplate template, int workspaceId) {
        template.setId(database.insert("idea_templates", TEMPLATE_COLUMNS, templateValues(template, workspaceId)));
    }

    public void updateTemplate(IdeaTemplate template) {
        String[] columns = java.util.Arrays.copyOf(TEMPLATE_COLUMNS, TEMPLATE_COLUMNS.length - 2);
        Object[] values = java.util.Arrays.copyOf(templateValues(template, 0), columns.length);
        database.updateById("idea_templates", columns, template.getId(), values);
    }

    public void deleteTemplate(IdeaTemplate template) {
        database.deleteById("idea_templates", template.getId());
    }
}
