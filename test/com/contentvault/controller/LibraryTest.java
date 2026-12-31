package com.contentvault.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.Test;

import com.contentvault.model.Attachment;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.ResearchType;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Tag;
import com.contentvault.model.VaultItem;

/** Content library, research vault, archive and trash. */
public class LibraryTest extends VaultTestBase {

    private Resource hook(String title) {
        Resource draft = new Resource();
        draft.setType(ResourceType.HOOK);
        draft.setTitle(title);
        draft.setBody("Stop scrolling");
        return app.library().create(draft);
    }

    private ResearchRecord research(String title) {
        ResearchRecord draft = new ResearchRecord();
        draft.setTitle(title);
        return app.research().create(draft);
    }

    private Resource upload(String name) throws IOException {
        return app.library().addFile(app.library().copyIn(file(name, "content of " + name)), null);
    }

    private long storedFiles() throws IOException {
        Path files = app.getFolder().resolve("files");
        if (!Files.exists(files)) {
            return 0;
        }
        try (var list = Files.list(files)) {
            return list.count();
        }
    }

    @Test
    public void uploadsAreCopiedAndRecognised() throws IOException {
        Resource image = upload("beach_photo.PNG");
        assertEquals(ResourceType.IMAGE, image.getType());
        assertEquals("beach photo", image.getTitle());
        assertEquals(ResourceType.SCREENSHOT, upload("Screenshot 12.png").getType());
        assertEquals(ResourceType.PDF, upload("report.pdf").getType());
        assertEquals(ResourceType.VIDEO, upload("clip.mp4").getType());
        assertEquals(ResourceType.AUDIO, upload("intro.mp3").getType());
        assertEquals(ResourceType.DOCUMENT, upload("plan.docx").getType());
        Files.delete(folder.getRoot().toPath().resolve("beach_photo.PNG")); // The library has its own copy.
        restart();
        Resource saved = model().getResources().get(0);
        assertEquals("content of beach_photo.PNG", Files.readString(app.library().getPath(saved.getFile())));
        assertEquals(26, saved.getFile().getSizeBytes());
        assertEquals("content of beach_photo.PNG", app.library().readStart(saved.getFile()));
    }

    @Test
    public void aRenamedResourceDownloadsUnderItsNewName() throws IOException {
        Resource image = upload("a.png");
        app.library().update(image, r -> r.setTitle("Cover: final / v2"));
        assertEquals("Cover final v2.png", app.library().getDownloadName(image));
        Path target = folder.getRoot().toPath().resolve("copy.png");
        app.library().saveCopy(image, target);
        assertEquals("content of a.png", Files.readString(target));
        Path text = folder.getRoot().toPath().resolve("hook.txt");
        app.library().saveCopy(hook("My hook"), text);
        assertEquals("Stop scrolling", Files.readString(text));
    }

    @Test
    public void badFilesAreRefused() throws IOException {
        for (Path bad : List.of(file("empty.txt", ""), folder.getRoot().toPath(), folder.getRoot().toPath().resolve("missing.txt"))) {
            try {
                app.library().copyIn(bad);
                assertTrue("Should have been refused", false);
            } catch (IOException expected) {
                assertFalse(expected.getMessage().isBlank());
            }
        }
        assertEquals(0, storedFiles());
    }

    @Test
    public void aRefusedUploadLeavesNoFileBehind() throws IOException {
        Attachment copy = app.library().copyIn(file("x.png", "x"));
        becomeViewer();
        assertFailsWith(RuntimeException.class, () -> {
            try {
                app.library().addFile(copy, null);
            } catch (IOException problem) {
                throw new AssertionError(problem);
            }
        });
        assertEquals(0, storedFiles());
    }

    @Test
    public void replacingAFileKeepsTheRecord() throws IOException {
        Resource image = upload("old.png");
        Idea idea = idea("Uses it");
        app.library().setIdeas(image, List.of(idea));
        app.library().replaceFile(image, app.library().copyIn(file("new.png", "newer")));
        assertEquals(1, storedFiles());
        restart();
        Resource saved = model().getResources().get(0);
        assertEquals("new.png", saved.getFile().getFileName());
        assertEquals(1, model().getIdeasUsing(saved).size());
    }

    @Test
    public void resourcesAreValidated() {
        Resource link = new Resource();
        link.setType(ResourceType.URL);
        link.setTitle("Link");
        assertRejected("url", "Enter the web address", () -> app.library().create(link));
        link.setUrl("example.com");
        assertEquals("https://example.com", app.library().create(link).getUrl());
        Resource empty = new Resource();
        empty.setType(ResourceType.SCRIPT);
        empty.setTitle("Script");
        assertRejected("body", "Write the script", () -> app.library().create(empty));
    }

    @Test
    public void linksBetweenIdeasAndResourcesWorkBothWays() {
        Resource hook = hook("Hook");
        ResearchRecord record = research("Study");
        Idea a = idea("A");
        Idea b = idea("B");
        app.library().setIdeas(hook, List.of(a, b));
        app.library().setIdeas(hook, List.of(b));
        app.ideas().update(a, i -> i.getResearch().add(record));
        restart();
        assertEquals(List.of("B"), model().getIdeasUsing(model().getResources().get(0)).stream().map(Idea::getTitle).toList());
        assertEquals(List.of("Hook"), reloaded(b).getResources().stream().map(Resource::getTitle).toList());
        ResearchRecord saved = model().getResearch().get(0);
        assertEquals(List.of("A"), model().getIdeasUsing(saved).stream().map(Idea::getTitle).toList());
        app.research().setIdeas(saved, List.of());
        assertTrue(reloaded(a).getResearch().isEmpty());
    }

    @Test
    public void researchKeepsAllItsDetails() throws IOException {
        ResearchRecord draft = new ResearchRecord();
        draft.setType(ResearchType.STATISTIC);
        draft.setTitle("Watch time");
        draft.setUrl("example.org/report");
        draft.setSource("Example Institute");
        draft.setPublishedOn(LocalDate.of(2026, 4, 1));
        draft.setKeyFindings(List.of("Short wins", "Mornings win"));
        draft.setNotes("Check again");
        ResearchRecord record = app.research().create(draft);
        app.research().attach(record, app.library().copyIn(file("data.csv", "a,b")));
        app.research().attach(record, app.library().copyIn(file("chart.png", "png")));
        app.research().renameFile(record.getAttachments().get(0), "Raw numbers");
        restart();
        ResearchRecord saved = model().getResearch().get(0);
        assertEquals("https://example.org/report", saved.getUrl());
        assertEquals(List.of("Short wins", "Mornings win"), saved.getKeyFindings());
        assertEquals(LocalDate.of(2026, 4, 1), saved.getPublishedOn());
        assertEquals(List.of("Raw numbers.csv", "chart.png"), saved.getAttachments().stream().map(Attachment::getFileName).toList());
        app.research().deleteFile(saved, saved.getAttachments().get(0));
        assertEquals(1, storedFiles());
        app.research().autosave(saved, r -> r.setNotes("Edited"));
        restart();
        assertEquals(1, model().getResearch().get(0).getAttachments().size());
        assertRejected("name", "cannot contain", () -> app.research().renameFile(model().getResearch().get(0).getAttachments().get(0), "a/b"));
    }

    @Test
    public void trashedItemsCanComeBack() {
        Idea idea = idea("Idea");
        Resource hook = hook("Hook");
        ResearchRecord record = research("Research");
        app.ideas().update(idea, i -> i.changeStatus(IdeaStatus.READY));
        List<VaultItem> all = List.of(idea, hook, record);
        app.trash().moveToTrash(all);
        restart();
        assertEquals(3, app.trash().getTrash().size());
        assertTrue(model().getActiveIdeas().isEmpty());
        assertRejected("item", "in the trash", () -> app.ideas().update(reloaded(idea), i -> i.setTitle("No")));
        app.trash().restore(app.trash().getTrash());
        restart();
        assertTrue(app.trash().getTrash().isEmpty());
        assertEquals(IdeaStatus.READY, reloaded(idea).getStatus());
    }

    @Test
    public void undoTakesItemsOutOfTheTrash() {
        Idea idea = idea("Oops");
        app.trash().moveToTrash(List.of(idea));
        model().getUndoStack().undo();
        assertFalse(idea.isTrashed());
        assertEquals(List.of(idea), model().getRecentlyAdded().newestFirst());
    }

    @Test
    public void deletingForeverRemovesEverything() throws IOException {
        Resource image = upload("photo.png");
        ResearchRecord record = research("Research");
        app.research().attach(record, app.library().copyIn(file("notes.txt", "n")));
        Idea idea = idea("Keep");
        Idea doomed = idea("Delete");
        app.ideas().link(idea, doomed);
        app.ideas().update(idea, i -> { i.getResources().add(image); i.getResearch().add(record); });
        try {
            app.trash().deleteForever(List.of(doomed));
            assertTrue("Should need the trash first", false);
        } catch (RuntimeException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("to the trash first"));
        }
        app.trash().moveToTrash(List.of(image, record, doomed));
        app.trash().emptyTrash();
        assertEquals(0, storedFiles());
        assertFalse(model().getUndoStack().canUndo());
        assertTrue(idea.getResources().isEmpty() && idea.getResearch().isEmpty());
        app.ideas().update(idea, i -> i.setNotes("Still saves"));
        restart();
        assertEquals(1, model().getAllItems().size());
        assertTrue(model().getLinks().isEmpty());
    }

    @Test
    public void archivedItemsReturnToTheirPlace() {
        Idea idea = idea("Idea");
        app.ideas().update(idea, i -> i.changeStatus(IdeaStatus.DEVELOPING));
        Resource hook = hook("Hook");
        app.trash().archive(List.of(idea, hook));
        restart();
        assertEquals(2, app.trash().getArchive().size());
        assertTrue(model().getActiveIdeas().isEmpty());
        app.trash().unarchive(app.trash().getArchive());
        assertEquals(IdeaStatus.DEVELOPING, reloaded(idea).getStatus());
        assertFalse(model().getResources().get(0).isArchived());
    }

    @Test
    public void tagsAreSharedByIdeasResourcesAndResearch() {
        Tag draft = new Tag();
        draft.setName("shared");
        Tag tag = app.organization().add(draft);
        Resource hook = hook("Hook");
        ResearchRecord record = research("Research");
        app.library().update(hook, r -> r.setTags(List.of(tag)));
        app.research().update(record, r -> r.setTags(List.of(tag)));
        restart();
        assertEquals("shared", model().getResources().get(0).getTags().get(0).getName());
        assertEquals("shared", model().getResearch().get(0).getTags().get(0).getName());
    }
}
