package com.contentvault.data;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.contentvault.model.Campaign;
import com.contentvault.model.CampaignStatus;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.Label;
import com.contentvault.model.LabelColor;
import com.contentvault.model.Resource;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;

/** Stores categories, tags, pillars, topics, collections and campaigns. */
public class LabelDao {

    private final Database database;

    public LabelDao(Database database) {
        this.database = database;
    }

    private static <T extends Label> T readLabel(T label, ResultSet row) throws SQLException {
        Rows.identity(label, row);
        label.setName(row.getString("name"));
        label.setDescription(row.getString("description"));
        label.setColor(Rows.choice(row, "color", LabelColor.class));
        return label;
    }

    public List<Category> findCategories(int workspaceId) {
        return database.query("SELECT * FROM categories WHERE workspace_id = ? ORDER BY position, name", row -> {
            Category category = readLabel(new Category(), row);
            category.setIcon(row.getString("icon"));
            category.setPosition(row.getInt("position"));
            return category;
        }, workspaceId);
    }

    public List<Tag> findTags(int workspaceId) {
        return database.query("SELECT * FROM tags WHERE workspace_id = ? ORDER BY name", row -> readLabel(new Tag(), row), workspaceId);
    }

    public List<ContentPillar> findPillars(int workspaceId) {
        return database.query("SELECT * FROM content_pillars WHERE workspace_id = ? ORDER BY name",
                row -> readLabel(new ContentPillar(), row), workspaceId);
    }

    /** Topics come before subtopics, so every parent is known when its children are read. */
    public List<Topic> findTopics(int workspaceId) {
        Map<Integer, Topic> byId = new HashMap<>();
        return database.query("SELECT * FROM topics WHERE workspace_id = ? ORDER BY parent_id IS NOT NULL, name", row -> {
            Topic topic = readLabel(new Topic(), row);
            topic.setParent(byId.get(row.getInt("parent_id")));
            byId.put(topic.getId(), topic);
            return topic;
        }, workspaceId);
    }

    public List<ContentCollection> findCollections(int workspaceId) {
        return database.query("SELECT * FROM collections WHERE workspace_id = ? ORDER BY name", row -> {
            ContentCollection collection = readLabel(new ContentCollection(), row);
            collection.setIcon(row.getString("icon"));
            return collection;
        }, workspaceId);
    }

    public List<Campaign> findCampaigns(int workspaceId) {
        return database.query("SELECT * FROM campaigns WHERE workspace_id = ? ORDER BY name", row -> {
            Campaign campaign = readLabel(new Campaign(), row);
            campaign.setGoal(row.getString("goal"));
            campaign.setStatus(Rows.choice(row, "status", CampaignStatus.class));
            campaign.setStartDate(Rows.date(row, "start_date"));
            campaign.setEndDate(Rows.date(row, "end_date"));
            return campaign;
        }, workspaceId);
    }

    public void insert(Label label, int workspaceId) {
        List<String> columns = new ArrayList<>(List.of("workspace_id", "created_at"));
        List<Object> values = new ArrayList<>(List.of(workspaceId, label.getCreatedAt()));
        addValues(label, columns, values);
        label.setId(database.insert(tableOf(label), columns.toArray(new String[0]), values.toArray()));
    }

    public void update(Label label) {
        List<String> columns = new ArrayList<>();
        List<Object> values = new ArrayList<>();
        addValues(label, columns, values);
        database.updateById(tableOf(label), columns.toArray(new String[0]), label.getId(), values.toArray());
    }

    public void delete(Label label) {
        database.deleteById(tableOf(label), label.getId());
    }

    private static String tableOf(Label label) {
        if (label instanceof Category) {
            return "categories";
        } else if (label instanceof Tag) {
            return "tags";
        } else if (label instanceof ContentPillar) {
            return "content_pillars";
        } else if (label instanceof Topic) {
            return "topics";
        } else if (label instanceof ContentCollection) {
            return "collections";
        }
        return "campaigns";
    }

    /** Adds the columns every label has, then the ones that only its own type has. */
    private static void addValues(Label label, List<String> columns, List<Object> values) {
        columns.addAll(List.of("name", "description", "color", "updated_at"));
        values.addAll(List.of(label.getName(), label.getDescription(), label.getColor(), label.getUpdatedAt()));
        if (label instanceof Category category) {
            columns.addAll(List.of("icon", "position"));
            values.addAll(List.of(category.getIcon(), category.getPosition()));
        } else if (label instanceof ContentCollection collection) {
            columns.add("icon");
            values.add(collection.getIcon());
        } else if (label instanceof Topic topic) {
            columns.add("parent_id");
            values.add(topic.getParent() == null ? null : topic.getParent().getId());
        } else if (label instanceof Campaign campaign) {
            columns.addAll(List.of("goal", "status", "start_date", "end_date"));
            values.add(campaign.getGoal());
            values.add(campaign.getStatus());
            values.add(campaign.getStartDate());
            values.add(campaign.getEndDate());
        }
    }

    /** Saves which items a collection holds and their order. */
    public void saveCollectionItems(ContentCollection collection) {
        database.update("DELETE FROM collection_ideas WHERE collection_id = ?", collection.getId());
        int position = 0;
        for (Idea idea : collection.getIdeas()) {
            database.update("INSERT INTO collection_ideas (collection_id, idea_id, position) VALUES (?, ?, ?)",
                    collection.getId(), idea.getId(), position++);
        }
        database.update("DELETE FROM collection_resources WHERE collection_id = ?", collection.getId());
        position = 0;
        for (Resource resource : collection.getResources()) {
            database.update("INSERT INTO collection_resources (collection_id, resource_id, position) VALUES (?, ?, ?)",
                    collection.getId(), resource.getId(), position++);
        }
    }
}
