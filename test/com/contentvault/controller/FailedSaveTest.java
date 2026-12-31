package com.contentvault.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import com.contentvault.controller.CalendarController.CalendarItem;
import com.contentvault.data.DataAccessException;
import com.contentvault.model.ActivityLog;
import com.contentvault.model.Attachment;
import com.contentvault.model.CalendarEntry;
import com.contentvault.model.Campaign;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.IdeaTemplate;
import com.contentvault.model.Label;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.SavedView;
import com.contentvault.model.Tag;
import com.contentvault.structure.Change;

/** What people see must be what is saved, also when saving fails, for example because the disk is full. */
public class FailedSaveTest extends VaultTestBase {

    /** An action that is supposed to fail. */
    private interface Action {
        void run() throws IOException;
    }

    private Idea idea;
    private Idea other;
    private Category category;
    private Category second;
    private Tag tag;
    private ContentCollection collection;
    private ContentCollection emptyCollection;
    private Campaign campaign;
    private Resource resource;
    private ResearchRecord record;
    private Attachment attachment;
    private Attachment upload;
    private CalendarEntry entry;
    private IdeaTemplate template;

    @Before
    public void fillVault() throws IOException {
        category = named(new Category(), "Guides");
        second = named(new Category(), "Stories");
        tag = named(new Tag(), "evergreen");
        collection = named(new ContentCollection(), "Series");
        emptyCollection = named(new ContentCollection(), "Leftovers");
        campaign = named(new Campaign(), "Launch");
        idea = idea("First", draft -> {
            draft.setCategory(category);
            draft.setTags(List.of(tag));
            draft.setPublishDate(LocalDate.of(2027, 3, 1));
        });
        other = idea("Second");
        Resource text = new Resource();
        text.setTitle("Opening");
        text.setType(ResourceType.HOOK);
        text.setBody("Listen.");
        resource = app.library().create(text);
        ResearchRecord source = new ResearchRecord();
        source.setTitle("Survey");
        record = app.research().create(source);
        attachment = app.library().copyIn(file("table.csv", "a,b"));
        app.research().attach(record, attachment);
        upload = app.library().copyIn(file("photo.txt", "words"));
        app.organization().addToCollection(collection, List.of(idea, other, resource));
        CalendarEntry draft = new CalendarEntry();
        draft.setTitle("Film it");
        draft.setDate(LocalDate.of(2027, 2, 1));
        entry = app.calendar().add(draft);
        template = app.ideas().saveAsTemplate(idea, "Guide", "");
        app.ideas().update(other, i -> i.setNotes("Saved")); // Something to undo.
    }

    private <L extends Label> L named(L label, String name) {
        label.setName(name);
        return app.organization().add(label);
    }

    /** Everything the program shows, as text. */
    private Map<String, Object> memory() throws IOException {
        Map<String, Object> memory = new LinkedHashMap<>();
        Path file = folder.getRoot().toPath().resolve("snapshot.json");
        app.export().exportWorkspace(file);
        memory.put("workspace", Files.readString(file).replaceAll("\"exportedAt\".*", ""));
        for (Idea each : model().getIdeas()) {
            memory.put(each.getKey(), List.of(each.getStatus(), each.getPosition(), each.isTrashed(), each.getUpdatedAt()));
        }
        memory.put("links", model().getLinks().size());
        memory.put("collections", model().getCollections().stream().map(each -> List.of(each.getName(), each.getIdeas(), each.getResources(),
                each.getUpdatedAt())).toList());
        memory.put("trashed", app.trash().getTrash());
        memory.put("templates", model().getTemplates().stream().map(each -> each.getName() + each.getDescription()).toList());
        memory.put("files", List.of(record.getAttachments().stream().map(Attachment::getFileName).toList(), resource.getFile() == null));
        memory.put("views", model().getSavedViews().stream().map(SavedView::getName).toList());
        memory.put("activity", new ArrayList<>(model().getActivity()).stream().map(ActivityLog::getDetails).toList());
        memory.put("recent", List.of(model().getRecentlyAdded().newestFirst(), model().getRecentlyViewed().newestFirst()));
        memory.put("me", app.getUser().getName() + " in " + model().getWorkspace().getName());
        return memory;
    }

    @Test
    public void nothingChangesWhenTheDatabaseIsGone() throws IOException {
        app.getDatabase().close();
        assertEquals("", tryEverything(true));
    }

    @Test
    public void nothingChangesWhenTheFirstWriteFails() throws IOException {
        app.getDatabase().update("PRAGMA query_only = ON");
        assertEquals("", tryEverything(true));
    }

    /** The history is written last, after everything else in a change. Things without a history are saved here. */
    @Test
    public void nothingChangesWhenTheLastWriteFails() throws IOException {
        app.getDatabase().update("CREATE TEMP TRIGGER full_disk BEFORE INSERT ON activity_logs BEGIN SELECT RAISE(ABORT, 'disk full'); END");
        assertEquals("", tryEverything(false));
        Map<String, Object> shown = memory();
        restart();
        record = model().getResearch().get(0);
        resource = model().getResources().get(0);
        assertEquals("What was shown is what is saved", shown.toString(), memory().toString());
    }

    /** Tries every kind of change and returns what went wrong. */
    private String tryEverything(boolean allMustFail) throws IOException {
        CalendarItem publication = app.calendar().getItems(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 1), new IdeaFilter(), false).get(0);
        Map<String, Action> actions = new LinkedHashMap<>();
        actions.put("write down ideas", () -> app.ideas().capture(List.of("New", "Newer")));
        actions.put("duplicate", () -> app.ideas().duplicate(List.of(idea)));
        actions.put("change an idea", () -> app.ideas().update(idea, i -> i.setNotes("Lost")));
        actions.put("type in an idea", () -> app.ideas().autosave(idea, i -> i.setScript("Lost")));
        actions.put("change many ideas", () -> app.ideas().updateAll(List.of(idea, other), i -> i.changeStatus(IdeaStatus.READY)));
        actions.put("move a card", () -> app.ideas().move(idea, IdeaStatus.READY, null));
        actions.put("reorder a card", () -> app.ideas().move(idea, IdeaStatus.INBOX, null));
        actions.put("link ideas", () -> app.ideas().link(idea, other));
        actions.put("choose collections", () -> app.ideas().setCollections(idea, List.of(emptyCollection)));
        actions.put("open an idea", () -> app.ideas().recordView(other));
        actions.put("save a template", () -> app.ideas().saveAsTemplate(idea, "Another", ""));
        actions.put("rename a template", () -> app.ideas().saveTemplate(template, "Renamed", "Changed"));
        actions.put("delete a template", () -> app.ideas().deleteTemplate(template));
        actions.put("save a filter", () -> app.ideas().saveView(SavedView.Scope.IDEAS, "Mine", ""));
        actions.put("add a label", () -> named(new Tag(), "new tag"));
        actions.put("rename a label", () -> app.organization().update(tag, t -> t.setName("renamed")));
        actions.put("delete a category", () -> app.organization().delete(category));
        actions.put("delete a tag", () -> app.organization().delete(tag));
        actions.put("delete a collection", () -> app.organization().delete(collection));
        actions.put("move a category", () -> app.organization().moveCategory(second, -1));
        actions.put("add to a collection", () -> app.organization().addToCollection(emptyCollection, List.of(idea)));
        actions.put("remove from a collection", () -> app.organization().removeFromCollection(collection, List.of(idea)));
        actions.put("reorder a collection", () -> app.organization().moveInCollection(collection, idea, 1));
        actions.put("add to a campaign", () -> app.organization().addToCampaign(campaign, List.of(idea)));
        actions.put("move a publication", () -> app.calendar().moveTo(publication, LocalDate.of(2027, 5, 5)));
        actions.put("add an entry", () -> app.calendar().add(new CalendarEntry(entry)));
        actions.put("change an entry", () -> app.calendar().update(entry, e -> e.setTitle("Lost")));
        actions.put("delete an entry", () -> app.calendar().delete(entry));
        actions.put("move to the trash", () -> app.trash().moveToTrash(List.of(idea, resource, record)));
        actions.put("archive", () -> app.trash().archive(List.of(idea, resource)));
        actions.put("change a resource", () -> app.library().update(resource, r -> r.setBody("Lost")));
        actions.put("use a resource in ideas", () -> app.library().setIdeas(resource, List.of(idea, other)));
        actions.put("add a file", () -> app.library().addFile(upload, null));
        actions.put("change research", () -> app.research().update(record, r -> r.setNotes("Lost")));
        actions.put("use research in ideas", () -> app.research().setIdeas(record, List.of(idea)));
        actions.put("attach a file", () -> app.research().attach(record, upload));
        actions.put("rename a file", () -> app.research().renameFile(attachment, "lost.csv"));
        actions.put("delete a file", () -> app.research().deleteFile(record, attachment));
        actions.put("change the own name", () -> app.auth().changeName("Lost"));
        actions.put("rename the workspace", () -> app.workspaces().rename("Lost"));
        actions.put("undo", () -> model().getUndoStack().undo());

        List<String> problems = new ArrayList<>();
        for (Map.Entry<String, Action> action : actions.entrySet()) {
            Map<String, Object> before = memory();
            Change undo = model().getUndoStack().peek();
            try {
                action.getValue().run();
                if (allMustFail) {
                    problems.add(action.getKey() + ": did not report the problem");
                }
            } catch (DataAccessException expected) {
                Map<String, Object> after = memory();
                before.forEach((part, value) -> {
                    if (!value.equals(after.get(part))) {
                        problems.add(action.getKey() + ": " + part + " changed from " + shorten(value) + " to " + shorten(after.get(part)));
                    }
                });
            } catch (RuntimeException unexpected) {
                problems.add(action.getKey() + ": " + unexpected);
            }
            if (allMustFail && undo != model().getUndoStack().peek()) {
                problems.add(action.getKey() + ": the undo steps changed");
            }
        }
        return String.join("\n", problems);
    }

    private static String shorten(Object value) {
        String text = String.valueOf(value);
        return text.length() > 160 ? text.length() + " characters" : text;
    }

    @Test
    public void aFileStaysWhenItsRecordCannotBeDeleted() throws IOException {
        Path stored = app.library().getPath(attachment);
        app.getDatabase().close();
        try {
            app.research().deleteFile(record, attachment);
            fail("Expected a problem");
        } catch (DataAccessException expected) {
            assertEquals("a,b", Files.readString(stored));
        }
        assertSame(attachment, record.getAttachments().get(0));
    }
}
