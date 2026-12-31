package com.contentvault.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.Test;

import com.contentvault.model.Campaign;
import com.contentvault.model.CampaignStatus;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.Label;
import com.contentvault.model.LabelColor;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;

public class OrganizationControllerTest extends VaultTestBase {

    private <T extends Label> T add(T label, String name) {
        label.setName(name);
        return app.organization().add(label);
    }

    @Test
    public void namesMustBeUniqueWithinAKind() {
        add(new Category(), "Tutorials");
        assertRejected("name", "category named \"TUTORIALS\" already exists", () -> add(new Category(), " TUTORIALS "));
        add(new Tag(), "Tutorials"); // A different kind may reuse the name.
        assertRejected("name", "cannot be empty", () -> add(new ContentPillar(), " "));
        assertEquals("camera", add(new Tag(), "#camera").getName());
        assertRejected("name", "already exists", () -> add(new Tag(), "Camera"));
    }

    @Test
    public void aRejectedEditIsTakenBackCompletely() {
        add(new Category(), "First");
        Category second = add(new Category(), "Second");
        assertRejected("name", "already exists", () -> app.organization().update(second, category -> {
            category.setIcon("rocket");
            category.setColor(LabelColor.RED);
            category.setDescription("Changed");
            category.setName("first");
        }));
        assertEquals("Second", second.getName());
        assertEquals("folder", second.getIcon());
        assertEquals("", second.getDescription());
        assertEquals(LabelColor.SLATE, second.getColor());
    }

    @Test
    public void categoriesKeepTheirDetailsAndOrder() {
        add(new Category(), "A");
        Category b = add(new Category(), "B");
        app.organization().update(b, category -> {
            category.setName("Bee");
            category.setIcon("rocket");
            category.setColor(LabelColor.TEAL);
        });
        app.organization().moveCategory(b, -1);
        app.organization().moveCategory(b, -1); // Already at the top.
        restart();
        assertEquals(List.of("Bee", "A"), model().getCategories().stream().map(Category::getName).toList());
        assertEquals("rocket", model().getCategories().get(0).getIcon());
        assertEquals(LabelColor.TEAL, model().getCategories().get(0).getColor());
    }

    @Test
    public void deletingALabelKeepsTheIdeas() {
        Category category = add(new Category(), "Gone");
        Tag tag = add(new Tag(), "gone");
        Topic topic = app.organization().findOrAddTopic("Topic", null);
        Topic subtopic = app.organization().findOrAddTopic("Subtopic", topic);
        Idea idea = idea("Stays", draft -> {
            draft.setCategory(category);
            draft.setTags(List.of(tag));
            draft.setTopics(List.of(topic, subtopic));
        });
        app.ideas().saveAsTemplate(idea, "Template", "");
        app.organization().delete(category);
        app.organization().delete(tag);
        app.organization().delete(topic);
        assertNull(idea.getCategory());
        assertFalse(model().getUndoStack().canUndo());
        app.ideas().update(idea, i -> i.setNotes("Still saves"));
        restart();
        assertNull(reloaded(idea).getCategory());
        assertTrue(reloaded(idea).getTags().isEmpty());
        assertTrue(reloaded(idea).getTopics().isEmpty());
        assertTrue(model().getTopics().isEmpty());
        assertNull(model().getTemplates().get(0).getContent().getCategory());
    }

    @Test
    public void topicsHaveOneLevelOfSubtopics() {
        Topic video = app.organization().findOrAddTopic("Video", null);
        assertSame(video, app.organization().findOrAddTopic(" video ", null));
        Topic light = app.organization().findOrAddTopic("Light", video);
        Topic audio = app.organization().findOrAddTopic("Audio", null);
        app.organization().findOrAddTopic("Light", audio); // The same name under another topic is fine.
        assertRejected("name", "cannot have its own", () -> app.organization().findOrAddTopic("Lamp", light));
        restart();
        assertEquals(4, model().getTopics().size());
    }

    @Test
    public void collectionsKeepTheirItemsInOrder() {
        ContentCollection collection = add(new ContentCollection(), "Series");
        Idea a = idea("A");
        Idea b = idea("B");
        Idea c = idea("C");
        Resource draft = new Resource();
        draft.setType(ResourceType.HOOK);
        draft.setTitle("Hook");
        draft.setBody("Text");
        Resource hook = app.library().create(draft);
        app.organization().addToCollection(collection, List.of(a, b, c, hook));
        app.organization().addToCollection(collection, List.of(a)); // Already inside.
        app.trash().moveToTrash(List.of(b));
        app.organization().moveInCollection(collection, c, -1); // Has to pass the trashed idea too.
        assertEquals(List.of(c, a, b), collection.getIdeas());
        app.organization().moveInCollection(collection, c, -1);
        restart();
        ContentCollection saved = model().getCollections().get(0);
        assertEquals(List.of("C", "A", "B"), saved.getIdeas().stream().map(Idea::getTitle).toList());
        assertEquals(1, saved.getResources().size());
        app.organization().removeFromCollection(saved, List.of(saved.getIdeas().get(0), saved.getResources().get(0)));
        restart();
        assertEquals(2, model().getCollections().get(0).getIdeas().size());
        assertTrue(model().getCollections().get(0).getResources().isEmpty());
    }

    @Test
    public void campaignsHaveDatesAndIdeas() {
        Campaign campaign = new Campaign();
        campaign.setStartDate(LocalDate.of(2027, 5, 2));
        campaign.setEndDate(LocalDate.of(2027, 5, 1));
        assertRejected("endDate", "on or after", () -> add(campaign, "Launch"));
        campaign.setEndDate(LocalDate.of(2027, 6, 1));
        add(campaign, "Launch");
        assertRejected("endDate", "on or after", () -> app.organization().update(campaign, c -> {
            c.setStatus(CampaignStatus.ACTIVE);
            c.setEndDate(LocalDate.of(2020, 1, 1));
        }));
        assertEquals(CampaignStatus.PLANNED, campaign.getStatus());
        Idea idea = idea("Teaser");
        app.organization().addToCampaign(campaign, List.of(idea));
        app.organization().addToCampaign(campaign, List.of(idea));
        restart();
        Campaign saved = model().getCampaigns().get(0);
        assertEquals(LocalDate.of(2027, 6, 1), saved.getEndDate());
        assertEquals(1, model().getIdeasIn(saved).size());
        assertEquals(1, model().countActiveIdeas(saved));
        app.organization().removeFromCampaign(saved, model().getIdeasIn(saved));
        assertEquals(0, model().getIdeasIn(saved).size());
        app.organization().delete(saved);
        restart();
        assertTrue(model().getCampaigns().isEmpty());
    }
}
