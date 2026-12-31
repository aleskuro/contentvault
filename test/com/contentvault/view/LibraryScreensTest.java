package com.contentvault.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.TransferHandler;

import org.junit.Test;

import com.contentvault.model.Attachment;
import com.contentvault.model.Campaign;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.ResearchType;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.VaultRow;

/** The content library, the Research Vault, collections and campaigns. */
public class LibraryScreensTest extends ViewTestBase {

    private Resource saved(ResourceType type, String title, String body) {
        Resource draft = new Resource();
        draft.setType(type);
        draft.setTitle(title);
        if (type.isText()) {
            draft.setBody(body);
        } else {
            draft.setUrl(body);
        }
        return app.library().create(draft);
    }

    /** Drops files from the desktop on a component. */
    private void dropFiles(JComponent target, Path... paths) {
        Transferable files = new Transferable() {
            @Override
            public DataFlavor[] getTransferDataFlavors() { return new DataFlavor[] { DataFlavor.javaFileListFlavor }; }

            @Override
            public boolean isDataFlavorSupported(DataFlavor flavor) { return flavor.equals(DataFlavor.javaFileListFlavor); }

            @Override
            public Object getTransferData(DataFlavor flavor) { return Stream.of(paths).map(Path::toFile).toList(); }
        };
        TransferHandler.TransferSupport drop = new TransferHandler.TransferSupport(target, files);
        assertTrue(target.getTransferHandler().canImport(drop));
        assertTrue(target.getTransferHandler().importData(drop));
        settle();
    }

    private Card card(String title) {
        return find(window.getCurrent(), Card.class, title);
    }

    // Content library

    @Test
    public void textsAreAddedAndEditedInPlace() {
        show(Page.LIBRARY);
        answer(() -> {
            type("Title", "Opening question");
            click("Add to library");
            assertTrue("A hook needs its text", texts().stream().anyMatch(text -> text != null && text.startsWith("Write the hook")));
            type("Text", "What did you throw away today?");
            click("Add to library");
        });
        click("New text or link");
        Resource hook = model().getResources().get(0);
        assertEquals(ResourceType.HOOK, hook.getType());
        assertTrue(card("Opening question").isVisible());

        text("Write or paste the text").setText("What did you keep today?");
        text("What is it good for?").setText("Openers");
        click("Close (Esc)");
        assertEquals("What did you keep today?", hook.getBody());
        assertEquals("Openers", hook.getDescription());
        assertNull(findOrNull(window.getCurrent(), JButton.class, "Close (Esc)"));
    }

    @Test
    public void aWebAddressIsCheckedWhenItIsComplete() {
        Resource link = saved(ResourceType.URL, "Reference", "https://example.com/a");
        show(Page.LIBRARY);
        click(card("Reference"));
        text("https://").setText("not an address");
        leaveField(text("https://"));
        assertEquals("https://example.com/a", link.getUrl());
        assertEquals("It stays for correction", "not an address", text("https://").getText());
        assertTrue(toast().contains("web address"));

        text("https://").setText("example.org/b");
        leaveField(text("https://"));
        assertEquals("https://example.org/b", link.getUrl());
        assertEquals("https://example.org/b", text("https://").getText());
    }

    @Test
    public void droppedFilesAreCopiedIntoTheLibrary() throws IOException {
        Path note = file("Shot list.txt", "1. Desk\n2. Window");
        show(Page.LIBRARY);
        dropFiles(window.getCurrent(), note);
        waitUntil("the file is added", () -> !model().getResources().isEmpty());
        Resource resource = model().getResources().get(0);
        assertEquals(ResourceType.DOCUMENT, resource.getType());
        assertEquals("Shot list", resource.getTitle());
        assertEquals("1. Desk\n2. Window", Files.readString(app.library().getPath(resource.getFile())));
        assertTrue("Its text can be read beside it", texts().contains("1. Desk\n2. Window"));
        assertEquals("File added to the library", toast());
    }

    @Test
    public void filesThatCannotBeAddedAreExplained() throws IOException {
        Path good = file("good.txt", "text");
        Path missing = good.resolveSibling("gone.txt");
        show(Page.LIBRARY);
        String[] shown = new String[1];
        answer(() -> {
            shown[0] = String.join("\n", texts());
            click("OK");
        });
        dropFiles(window.getCurrent(), missing, good);
        waitUntil("the message appears", () -> shown[0] != null);
        assertTrue(shown[0], shown[0].contains("gone.txt"));
        assertEquals("The other file was still added", 1, model().getResources().size());
    }

    @Test
    public void theLibraryIsFilteredAndSearched() {
        saved(ResourceType.HOOK, "Question", "Did you know?");
        saved(ResourceType.CAPTION, "Launch text", "Out now");
        show(Page.LIBRARY);
        assertTrue(isShown("2 items"));
        click("Type");
        choose("Caption");
        press(openList(), "ESCAPE");
        assertTrue(isShown("1 item"));
        assertNull(findOrNull(window.getCurrent(), Card.class, "Question"));
        text("Search the library").setText("did you");
        waitUntil("the search has run", () -> isShown("Nothing matches"));
    }

    @Test
    public void archivingAndDeletingClosesTheDetails() {
        Resource hook = saved(ResourceType.HOOK, "Question", "Did you know?");
        Idea idea = idea("Uses it", details -> details.setResources(List.of(hook)));
        show(Page.LIBRARY);
        click(card("Question"));
        click(find(window.getCurrent(), JButton.class, "Trash"));
        assertTrue(hook.isTrashed());
        assertEquals("Moved to the trash. It was used in 1 idea.", toast());
        assertTrue(isShown("The library is empty"));
        click("Undo");
        assertFalse(hook.isTrashed());
        assertEquals(List.of(hook), idea.getResources());

        click(card("Question"));
        click(find(window.getCurrent(), JButton.class, "Archive"));
        assertTrue(hook.isArchived());
        click(find(window.getCurrent(), JButton.class, "Take out of the archive"));
        assertFalse(hook.isArchived());
    }

    @Test
    public void ideasAreLinkedFromTheLibrary() {
        Resource hook = saved(ResourceType.HOOK, "Question", "Did you know?");
        Idea idea = idea("Needs a hook");
        show(Page.LIBRARY);
        click(card("Question"));
        click("Link an idea");
        choose("Needs a hook");
        press(openList(), "ESCAPE");
        assertEquals(List.of(hook), idea.getResources());
        click("Remove Needs a hook");
        assertTrue(idea.getResources().isEmpty());
    }

    // Research

    @Test
    public void researchIsWrittenDownAndCompleted() {
        Idea idea = idea("Needs proof");
        show(Page.RESEARCH);
        answer(() -> {
            type("Title", "Survey of 500 viewers");
            choose("Type", "Statistic");
            type("Web address", "ht tp:/broken");
            click("Create record");
            assertTrue("The address is wrong", model().getResearch().isEmpty());
            type("Web address", "https://example.com/survey");
            click("Create record");
        });
        click("New research");
        ResearchRecord record = model().getResearch().get(0);
        assertEquals(ResearchType.STATISTIC, record.getType());

        click("Add a finding");
        text("One finding per line").setText("62% watch without sound");
        text("Author, site or publisher").setText("Example Institute");
        field(window.getCurrent(), javax.swing.JTextField.class, "Published on").setText("2027-01-20");
        leaveField(field(window.getCurrent(), javax.swing.JTextField.class, "Published on"));
        click("Link an idea");
        choose("Needs proof");
        press(openList(), "ESCAPE");
        show(Page.IDEAS);
        assertEquals(List.of("62% watch without sound"), record.getKeyFindings());
        assertEquals("Example Institute", record.getSource());
        assertEquals(LocalDate.of(2027, 1, 20), record.getPublishedOn());
        assertEquals(List.of(record), idea.getResearch());
    }

    @Test
    public void filesAreAttachedRenamedAndDeleted() throws IOException {
        ResearchRecord draft = new ResearchRecord();
        draft.setTitle("Report");
        ResearchRecord record = app.research().create(draft);
        show(Page.RESEARCH);
        dropFiles(findAll(window.getCurrent(), com.contentvault.view.library.ResearchPanel.class).get(0), file("table.csv", "a,b"));
        waitUntil("the file is attached", () -> !record.getAttachments().isEmpty());
        Attachment attachment = record.getAttachments().get(0);
        Path stored = app.library().getPath(attachment);

        answer(() -> {
            type("File name", "");
            click("Rename");
            type("File name", "numbers.csv");
            click("Rename");
        });
        click("Rename table.csv");
        assertEquals("numbers.csv", attachment.getFileName());

        answer("Cancel");
        click("Delete numbers.csv");
        assertEquals(1, record.getAttachments().size());
        answer("Delete file");
        click("Delete numbers.csv");
        assertTrue(record.getAttachments().isEmpty());
        assertFalse(Files.exists(stored));
    }

    @Test
    public void theListAndTheDetailsStayTogether() {
        for (String title : List.of("First source", "Second source")) {
            ResearchRecord draft = new ResearchRecord();
            draft.setTitle(title);
            app.research().create(draft);
        }
        show(Page.RESEARCH);
        assertEquals("Second source", text("Title").getText());
        click(find(VaultRow.class, "First source"));
        assertEquals("First source", text("Title").getText());
        click("Move to the trash");
        assertEquals("Second source", text("Title").getText());
        text("Search research").setText("nothing like this");
        waitUntil("the search has run", () -> isShown("No record matches."));
    }

    // Collections and campaigns

    @Test
    public void aCollectionIsBuiltByHand() {
        Idea first = idea("Part one");
        Idea second = idea("Part two");
        Resource hook = saved(ResourceType.HOOK, "Series hook", "Again?");
        show(Page.COLLECTIONS);
        answer(() -> {
            click("Create collection");
            assertTrue(texts().contains("Name cannot be empty"));
            type("Name", "Desk series");
            click("Create collection");
        });
        click("New collection");
        ContentCollection collection = model().getCollections().get(0);
        click(card("Open Desk series"));
        assertTrue(isShown("Nothing in here yet"));
        for (String title : List.of("Part one", "Part two")) {
            click("Add ideas");
            choose(title);
        }
        click("Add from library");
        choose("Series hook");
        assertEquals(List.of(first, second), collection.getIdeas());
        assertEquals(List.of(hook), collection.getResources());

        click("Move Part two up");
        assertEquals(List.of(second, first), collection.getIdeas());
        click("Remove from this collection");
        assertEquals(List.of(first), collection.getIdeas());
        restart();
        assertEquals(1, model().getCollections().get(0).getIdeas().size());

        window.openCollection(model().getCollections().get(0));
        settle();
        answer("Delete collection");
        click("Delete this collection");
        assertTrue(model().getCollections().isEmpty());
        assertEquals("Its ideas stay", 2, model().getIdeas().size());
        assertFalse(window.getCurrent().getTitle().equals("Desk series"));
    }

    @Test
    public void aCampaignHasAPeriod() {
        show(Page.COLLECTIONS);
        click("Campaigns");
        answer(() -> {
            type("Name", "Spring launch");
            type("Start", "2027-03-20");
            type("End", "2027-03-01");
            click("Create campaign");
            assertTrue("The end is before the start", model().getCampaigns().isEmpty());
            type("End", "2027-04-10");
            click("Create campaign");
        });
        click("New campaign");
        Campaign campaign = model().getCampaigns().get(0);
        click(card("Open Spring launch"));
        answer(() -> {
            type("Title", "Teaser");
            click("Create idea");
        });
        click(find(window.getCurrent(), JButton.class, "New idea"));
        assertEquals(List.of(campaign), model().getIdeas().get(0).getCampaigns());
        assertTrue(isShown("0 of 1 idea published"));
        click("Remove from this campaign");
        assertTrue(model().getIdeas().get(0).getCampaigns().isEmpty());
    }

}
