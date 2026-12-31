package com.contentvault.data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import com.contentvault.model.BaseEntity;
import com.contentvault.model.Campaign;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaLink;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;
import com.contentvault.model.VaultModel;
import com.contentvault.model.Workspace;

/** Reads one workspace into a {@link VaultModel} and connects its records to each other. */
public class VaultLoader {

    private static final int ACTIVITY_LIMIT = 200;

    private final Database database;

    public VaultLoader(Database database) {
        this.database = database;
    }

    public VaultModel load(Workspace workspace, int userId) {
        int id = workspace.getId();
        VaultModel model = new VaultModel(workspace);
        LabelDao labels = new LabelDao(database);
        IdeaDao ideaDao = new IdeaDao(database);
        LibraryDao library = new LibraryDao(database);
        PlanningDao planning = new PlanningDao(database);

        model.getCategories().addAll(labels.findCategories(id));
        model.getTags().addAll(labels.findTags(id));
        model.getPillars().addAll(labels.findPillars(id));
        model.getTopics().addAll(labels.findTopics(id));
        model.getCollections().addAll(labels.findCollections(id));
        model.getCampaigns().addAll(labels.findCampaigns(id));

        Map<Integer, Category> categories = byId(model.getCategories());
        model.getIdeas().addAll(ideaDao.findAll(id, categories::get));
        model.getTemplates().addAll(ideaDao.findTemplates(id, categories::get));
        model.getResources().addAll(library.findResources(id));
        model.getResearch().addAll(library.findResearch(id));

        Map<Integer, Idea> ideas = byId(model.getIdeas());
        Map<Integer, Resource> resources = byId(model.getResources());
        Map<Integer, ResearchRecord> research = byId(model.getResearch());
        library.loadAttachments(id, resources, research);

        Map<Integer, Tag> tags = byId(model.getTags());
        Map<Integer, ContentPillar> pillars = byId(model.getPillars());
        Map<Integer, Topic> topics = byId(model.getTopics());
        Map<Integer, Campaign> campaigns = byId(model.getCampaigns());
        Map<Integer, ContentCollection> collections = byId(model.getCollections());
        connect("idea_tags", "idea_id", ideas, "tag_id", tags, (idea, tag) -> idea.getTags().add(tag));
        connect("idea_pillars", "idea_id", ideas, "pillar_id", pillars, (idea, pillar) -> idea.getPillars().add(pillar));
        connect("idea_topics", "idea_id", ideas, "topic_id", topics, (idea, topic) -> idea.getTopics().add(topic));
        connect("idea_campaigns", "idea_id", ideas, "campaign_id", campaigns, (idea, campaign) -> idea.getCampaigns().add(campaign));
        connect("idea_resources", "idea_id", ideas, "resource_id", resources, (idea, resource) -> idea.getResources().add(resource));
        connect("idea_research", "idea_id", ideas, "research_id", research, (idea, record) -> idea.getResearch().add(record));
        connect("idea_links", "first_id", ideas, "second_id", ideas, (a, b) -> model.getLinks().add(new IdeaLink(a, b)));
        connect("resource_tags", "resource_id", resources, "tag_id", tags, (resource, tag) -> resource.getTags().add(tag));
        connect("research_tags", "research_id", research, "tag_id", tags, (record, tag) -> record.getTags().add(tag));
        connect("collection_ideas", "collection_id", collections, "idea_id", ideas, (group, idea) -> group.getIdeas().add(idea));
        connect("collection_resources", "collection_id", collections, "resource_id", resources,
                (group, resource) -> group.getResources().add(resource));

        model.getEntries().addAll(planning.findEntries(id, ideas::get));
        model.getSavedViews().addAll(planning.findSavedViews(id, userId));
        model.getActivity().addAll(planning.findRecentActivity(id, ACTIVITY_LIMIT));
        fillRecentQueues(model, ideas, userId);
        return model;
    }

    private static <T extends BaseEntity> Map<Integer, T> byId(List<T> records) {
        Map<Integer, T> map = new HashMap<>();
        for (T record : records) {
            map.put(record.getId(), record);
        }
        return map;
    }

    /** Reads a link table and joins each pair whose two sides are both in this workspace. */
    private <A, B> void connect(String table, String ownerColumn, Map<Integer, A> owners, String targetColumn,
            Map<Integer, B> targets, BiConsumer<A, B> join) {
        String order = table.startsWith("collection_") ? "position" : "rowid";
        database.query("SELECT " + ownerColumn + ", " + targetColumn + " FROM " + table + " ORDER BY " + order, row -> {
            A owner = owners.get(row.getInt(1));
            B target = targets.get(row.getInt(2));
            if (owner != null && target != null) {
                join.accept(owner, target);
            }
            return null;
        });
    }

    private void fillRecentQueues(VaultModel model, Map<Integer, Idea> ideas, int userId) {
        for (Idea idea : model.getExistingIdeas()) {
            model.getRecentlyAdded().add(idea); // In ID order, so the newest ends up at the back.
        }
        database.query("SELECT idea_id FROM recent_views WHERE user_id = ? ORDER BY viewed_at, rowid", row -> {
            Idea idea = ideas.get(row.getInt(1));
            if (idea != null) {
                model.getRecentlyViewed().add(idea);
            }
            return null;
        }, userId);
    }
}
