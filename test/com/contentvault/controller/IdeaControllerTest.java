package com.contentvault.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentDraft;
import com.contentvault.model.ContentFormat;
import com.contentvault.model.DraftField;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.IdeaTemplate;
import com.contentvault.model.Objective;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;
import com.contentvault.util.AccessDeniedException;

public class IdeaControllerTest extends VaultTestBase {

    private List<String> column(IdeaStatus status) {
        return model().getColumn(status).stream().map(Idea::getTitle).toList();
    }

    @Test
    public void anIdeaOnlyNeedsATitle() {
        Idea idea = idea("  Desk setup tour  ");
        assertEquals("Desk setup tour", idea.getTitle());
        assertEquals("CV-1", idea.getKey());
        assertEquals("CV-2", idea("Second").getKey());
        assertEquals(IdeaStatus.INBOX, idea.getStatus());
        assertRejected("title", "cannot be empty", () -> idea("   "));
        assertRejected("title", "at most 300", () -> idea("x".repeat(301)));
        assertEquals(2, model().getIdeas().size());
    }

    @Test
    public void everyFieldSurvivesARestart() {
        Category category = app.organization().add(named(new Category(), "Tutorials"));
        Tag tag = app.organization().add(named(new Tag(), "camera"));
        Topic topic = app.organization().findOrAddTopic("Video", null);
        Topic subtopic = app.organization().findOrAddTopic("Lighting", topic);
        Idea idea = idea("Everything", draft -> {
            draft.setDescription("Description");
            draft.setPriority(Priority.URGENT);
            draft.setCategory(category);
            draft.setPlatform(Platform.YOUTUBE);
            draft.setFormat(ContentFormat.LONG_VIDEO);
            draft.setObjective(Objective.EDUCATION);
            draft.setTargetAudience("Beginners");
            draft.setCoreMessage("Core");
            draft.setAudienceProblem("Problem");
            draft.setAngle("Angle");
            draft.setHook("Hook ✨");
            draft.setAlternativeHooks(List.of("One", "Two"));
            draft.setTalkingPoints(List.of("First", "Second", "Third"));
            draft.setOutline("Outline\nwith lines");
            draft.setScript("Script");
            draft.setCaption("Caption");
            draft.setCallToAction("Subscribe");
            draft.setNotes("Notes");
            draft.setEffortHours(6);
            draft.setDueDate(LocalDate.of(2027, 2, 1));
            draft.setPublishDate(LocalDate.of(2027, 2, 3));
            draft.setPublishTime(LocalTime.of(18, 30));
            draft.setTags(List.of(tag));
            draft.setTopics(List.of(topic, subtopic));
        });
        restart();
        Idea saved = reloaded(idea);
        assertEquals("", ChangeDescriber.describe(clearLabels(idea), clearLabels(saved)));
        assertEquals("Tutorials", saved.getCategory().getName());
        assertEquals(List.of("camera"), saved.getTags().stream().map(Tag::getName).toList());
        assertEquals("Video", saved.getTopics().get(1).getParent().getName());
        assertEquals(idea.getCreatedAt(), saved.getCreatedAt());
        assertEquals(idea.getUpdatedAt(), saved.getUpdatedAt());
        assertEquals("CV-2", idea("Next number").getKey());
    }

    private static Idea clearLabels(Idea idea) {
        Idea copy = new Idea(idea);
        copy.setCategory(null);
        copy.setTags(List.of());
        copy.setTopics(List.of());
        return copy;
    }

    private static <T extends com.contentvault.model.Label> T named(T label, String name) {
        label.setName(name);
        return label;
    }

    @Test
    public void editingIsSavedAndDescribed() {
        Idea idea = idea("Draft");
        app.ideas().update(idea, i -> {
            i.setTitle("Final");
            i.setPriority(Priority.HIGH);
            i.setDueDate(LocalDate.of(2027, 3, 1));
        });
        restart();
        assertEquals("Final", reloaded(idea).getTitle());
        var history = app.ideas().getHistory(idea);
        assertEquals(List.of("updated", "created"), history.stream().map(log -> log.getAction()).toList());
        assertEquals("Title: Draft → Final\nPriority: No priority → High\nDue date: None → 1 Mar 2027", history.get(0).getDetails());
    }

    @Test
    public void anInvalidEditChangesNothing() {
        Idea idea = idea("Keep me");
        assertRejected("title", "cannot be empty", () -> app.ideas().update(idea, i -> {
            i.setNotes("half done");
            i.setTitle(" ");
        }));
        assertEquals("Keep me", idea.getTitle());
        assertEquals("", idea.getNotes());
        assertRejected("publishTime", "publication date", () -> app.ideas().update(idea, i -> i.setPublishTime(LocalTime.NOON)));
        assertRejected("effort", "negative", () -> app.ideas().update(idea, i -> i.setEffortHours(-1)));
        assertFalse(model().getUndoStack().canUndo());
    }

    @Test
    public void savingWithoutAChangeLeavesNoTrace() {
        Idea idea = idea("Same");
        var updated = idea.getUpdatedAt();
        app.ideas().update(idea, i -> i.setTitle("Same"));
        assertEquals(updated, idea.getUpdatedAt());
        assertEquals(1, app.ideas().getHistory(idea).size());
        assertFalse(model().getUndoStack().canUndo());
    }

    @Test
    public void changesCanBeUndoneAndRedone() {
        Idea idea = idea("Undo me");
        app.ideas().update(idea, i -> i.setPriority(Priority.HIGH));
        app.ideas().update(idea, i -> i.changeStatus(IdeaStatus.READY));
        model().getUndoStack().undo();
        assertEquals(IdeaStatus.INBOX, idea.getStatus());
        assertEquals(Priority.HIGH, idea.getPriority());
        model().getUndoStack().undo();
        assertEquals(Priority.NONE, idea.getPriority());
        model().getUndoStack().redo();
        restart();
        assertEquals(Priority.HIGH, reloaded(idea).getPriority());
    }

    @Test
    public void undoingAPropertyNeverLosesTypedText() {
        Idea idea = idea("Typing");
        app.ideas().update(idea, i -> i.setPriority(Priority.HIGH));
        app.ideas().autosave(idea, i -> i.setScript("Hel"));
        app.ideas().autosave(idea, i -> i.setScript("Hello world"));
        app.ideas().autosave(idea, i -> i.setNotes("Note"));
        model().getUndoStack().undo();
        assertEquals("", idea.getNotes());
        assertEquals("Hello world", idea.getScript());
        model().getUndoStack().undo();
        assertEquals("One burst of typing is one step", "", idea.getScript());
        assertEquals(Priority.HIGH, idea.getPriority());
        model().getUndoStack().redo();
        assertEquals("Hello world", idea.getScript());
    }

    @Test
    public void typingMakesOneHistoryEntry() {
        Idea idea = idea("Quiet history");
        for (String text : List.of("a", "ab", "abc")) {
            app.ideas().autosave(idea, i -> i.setNotes(text));
        }
        app.ideas().autosave(idea, i -> i.setScript("x"));
        assertEquals(List.of("Edited script", "Edited notes", ""), app.ideas().getHistory(idea).stream().map(log -> log.getDetails()).toList());
    }

    @Test
    public void quickCaptureKeepsTheTypedOrder() {
        idea("Older");
        List<Idea> captured = app.ideas().capture(List.of("First", "  ", "Second", "Third"));
        assertEquals(List.of("First", "Second", "Third"), captured.stream().map(Idea::getTitle).toList());
        assertEquals(List.of("First", "Second", "Third", "Older"), column(IdeaStatus.INBOX));
        assertRejected("title", "Write an idea", () -> app.ideas().capture(List.of("", " ")));
    }

    @Test
    public void statusChangesKeepTheirDates() {
        Idea idea = idea("Lifecycle");
        for (IdeaStatus status : IdeaStatus.values()) {
            app.ideas().update(idea, i -> i.changeStatus(status));
            assertEquals(status, idea.getStatus());
        }
        assertNotNull(idea.getPublishedAt());
        app.trash().unarchive(List.of(idea));
        assertEquals(IdeaStatus.PUBLISHED, idea.getStatus());
        app.ideas().update(idea, i -> i.changeStatus(IdeaStatus.READY));
        assertNull(idea.getPublishedAt());
        restart();
        assertEquals(IdeaStatus.READY, reloaded(idea).getStatus());
    }

    @Test
    public void cardsMoveOnTheBoardAndStayThere() {
        Idea c = idea("C");
        Idea b = idea("B");
        Idea a = idea("A");
        assertEquals(List.of("A", "B", "C"), column(IdeaStatus.INBOX));
        app.ideas().move(a, IdeaStatus.INBOX, b);
        assertEquals(List.of("B", "A", "C"), column(IdeaStatus.INBOX));
        app.ideas().move(c, IdeaStatus.INBOX, null);
        assertEquals(List.of("C", "B", "A"), column(IdeaStatus.INBOX));
        app.ideas().move(b, IdeaStatus.READY, null);
        app.ideas().move(c, IdeaStatus.READY, b);
        restart();
        assertEquals(List.of("B", "C"), column(IdeaStatus.READY));
        assertEquals(List.of("A"), column(IdeaStatus.INBOX));
    }

    @Test
    public void manyMovesToTheSameSpotKeepTheOrder() {
        Idea top = idea("Top");
        List<Idea> others = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            others.add(idea("Card " + i));
        }
        app.ideas().move(top, IdeaStatus.INBOX, null);
        for (int i = 0; i < 80; i++) {
            Idea moving = others.get(i % 4);
            app.ideas().move(moving, IdeaStatus.INBOX, top);
            assertEquals("Top", column(IdeaStatus.INBOX).get(0));
            assertEquals(moving.getTitle(), column(IdeaStatus.INBOX).get(1));
        }
        app.ideas().move(top, IdeaStatus.INBOX, top); // Dropped on itself.
        assertEquals("Top", column(IdeaStatus.INBOX).get(0));
    }

    @Test
    public void movingACardCanBeUndone() {
        Idea b = idea("B");
        Idea a = idea("A");
        app.ideas().move(a, IdeaStatus.INBOX, b);
        model().getUndoStack().undo();
        assertEquals(List.of("A", "B"), column(IdeaStatus.INBOX));
        app.ideas().move(b, IdeaStatus.READY, null);
        model().getUndoStack().undo();
        assertEquals(List.of("A", "B"), column(IdeaStatus.INBOX));
    }

    @Test
    public void bulkChangesAreOneStep() {
        List<Idea> ideas = List.of(idea("3"), idea("2"), idea("1"));
        List<Idea> inOrder = model().getColumn(IdeaStatus.INBOX);
        app.ideas().updateAll(inOrder, i -> i.changeStatus(IdeaStatus.BACKLOG));
        assertEquals(List.of("1", "2", "3"), column(IdeaStatus.BACKLOG));
        model().getUndoStack().undo();
        assertEquals(List.of("1", "2", "3"), column(IdeaStatus.INBOX));
        assertRejected("title", "cannot be empty", () -> app.ideas().updateAll(ideas, i -> i.setTitle(i.getTitle().equals("2") ? "" : "changed")));
        assertEquals("One bad item stops the whole change", List.of("1", "2", "3"), column(IdeaStatus.INBOX));
    }

    @Test
    public void duplicatesAreCopiesWithoutDates() {
        Idea original = idea("Original", draft -> {
            draft.setHook("Hook");
            draft.setDueDate(LocalDate.of(2027, 1, 1));
            draft.setTalkingPoints(List.of("a"));
        });
        app.ideas().update(original, i -> i.changeStatus(IdeaStatus.PUBLISHED));
        Idea copy = app.ideas().duplicate(List.of(original)).get(0);
        assertEquals("Original (copy)", copy.getTitle());
        assertEquals("Hook", copy.getHook());
        assertEquals(IdeaStatus.BACKLOG, copy.getStatus());
        assertNull(copy.getDueDate());
        assertNull(copy.getPublishedAt());
        copy.getTalkingPoints().add("b");
        assertEquals("The copy has its own lists", 1, original.getTalkingPoints().size());
        assertEquals("CV-2", copy.getKey());
    }

    @Test
    public void similarIdeasAreFound() {
        Idea first = idea("Morning routine for busy creators");
        idea("Camera buying guide");
        assertSame(first, app.ideas().findSimilar("Morning routines for creators", null).get(0).idea());
        assertTrue(app.ideas().findSimilar("Morning routine for busy creators", first).isEmpty());
        Idea second = idea("A morning routine for busy creators");
        assertEquals(List.of(List.of(first, second)), app.ideas().findDuplicates());
    }

    @Test
    public void relatedIdeasWorkBothWays() {
        Idea a = idea("A");
        Idea b = idea("B");
        app.ideas().link(b, a);
        app.ideas().link(a, b); // Already linked.
        assertRejected("related", "itself", () -> app.ideas().link(a, a));
        restart();
        assertEquals(List.of("B"), model().getRelatedIdeas(reloaded(a)).stream().map(Idea::getTitle).toList());
        assertEquals(List.of("A"), model().getRelatedIdeas(reloaded(b)).stream().map(Idea::getTitle).toList());
        app.ideas().unlink(reloaded(b), reloaded(a));
        restart();
        assertTrue(model().getLinks().isEmpty());
    }

    @Test
    public void relatedIdeasAreSuggested() {
        Tag tag = app.organization().add(named(new Tag(), "travel"));
        Topic topic = app.organization().findOrAddTopic("Japan", null);
        Idea a = idea("Tokyo food guide", i -> { i.setTags(List.of(tag)); i.setTopics(List.of(topic)); });
        Idea b = idea("Packing for winter", i -> { i.setTags(List.of(tag)); i.setTopics(List.of(topic)); });
        idea("Unrelated tax tips");
        assertEquals(List.of(b), app.ideas().suggestRelated(a));
        app.ideas().link(a, b);
        assertTrue(app.ideas().suggestRelated(a).isEmpty());
    }

    @Test
    public void versionsCanBeRestored() {
        Idea idea = idea("Script work");
        assertRejected("draft", "Write something", () -> app.ideas().saveDraft(idea, DraftField.SCRIPT, ""));
        app.ideas().autosave(idea, i -> i.setScript("Version one"));
        ContentDraft first = app.ideas().saveDraft(idea, DraftField.SCRIPT, "First");
        app.ideas().autosave(idea, i -> i.setScript("Version two"));
        app.ideas().restoreDraft(idea, first);
        restart();
        assertEquals("Version one", reloaded(idea).getScript());
        List<ContentDraft> drafts = app.ideas().getDrafts(idea);
        assertEquals("The replaced text was kept", List.of("Version one", "Version two"), drafts.stream().map(ContentDraft::getBody).sorted().toList());
        app.ideas().deleteDraft(drafts.get(0));
        assertEquals(1, app.ideas().getDrafts(idea).size());
    }

    @Test
    public void templatesFillInNewIdeas() {
        Category category = app.organization().add(named(new Category(), "Reviews"));
        Idea source = idea("Camera review", i -> {
            i.setCategory(category);
            i.setOutline("1. Intro\n2. Test");
            i.setPlatform(Platform.YOUTUBE);
            i.setDueDate(LocalDate.of(2027, 1, 1));
        });
        app.ideas().saveAsTemplate(source, "Review", "For product reviews");
        assertRejected("name", "already exists", () -> app.ideas().saveAsTemplate(source, "review", ""));
        restart();
        IdeaTemplate template = model().getTemplates().get(0);
        Idea draft = app.ideas().draftFrom(template);
        assertEquals("", draft.getTitle());
        draft.setTitle("Lens review");
        Idea created = app.ideas().create(draft);
        assertEquals("1. Intro\n2. Test", created.getOutline());
        assertEquals("Reviews", created.getCategory().getName());
        assertNull(created.getDueDate());
        app.ideas().saveTemplate(template, "Product review", "Changed");
        app.ideas().deleteTemplate(template);
        restart();
        assertTrue(model().getTemplates().isEmpty());
    }

    @Test
    public void collectionsOfAnIdeaCanBeSet() {
        ContentCollection first = app.organization().add(named(new ContentCollection(), "Series"));
        ContentCollection second = app.organization().add(named(new ContentCollection(), "Best"));
        Idea idea = idea("Grouped");
        app.ideas().setCollections(idea, List.of(first, second));
        app.ideas().setCollections(idea, List.of(second));
        restart();
        assertEquals(List.of("Best"), model().getCollectionsOf(reloaded(idea)).stream().map(ContentCollection::getName).toList());
    }

    @Test
    public void recentIdeasAreRemembered() {
        List<Idea> ideas = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            ideas.add(idea("Idea " + i));
        }
        assertEquals(10, model().getRecentlyAdded().size());
        app.ideas().recordView(ideas.get(3));
        app.ideas().recordView(ideas.get(5));
        app.ideas().recordView(ideas.get(3));
        restart();
        assertEquals("Idea 11", model().getRecentlyAdded().newestFirst().get(0).getTitle());
        assertEquals(List.of("Idea 3", "Idea 5"), model().getRecentlyViewed().newestFirst().stream().map(Idea::getTitle).toList());
    }

    @Test
    public void viewersCannotChangeAnything() {
        Idea idea = idea("Read only");
        becomeViewer();
        List<Runnable> actions = List.of(() -> idea("New"), () -> app.ideas().update(idea, i -> i.setTitle("Changed")),
                () -> app.ideas().move(idea, IdeaStatus.READY, null), () -> app.trash().moveToTrash(List.of(idea)),
                () -> app.ideas().duplicate(List.of(idea)), () -> app.organization().add(named(new Tag(), "tag")),
                () -> app.ideas().saveAsTemplate(idea, "T", ""));
        for (Runnable action : actions) {
            assertFailsWith(AccessDeniedException.class, action);
        }
        assertEquals("Read only", idea.getTitle());
        assertEquals(1, model().getIdeas().size());
    }
}
