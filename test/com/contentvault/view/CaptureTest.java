package com.contentvault.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComponent;

import org.junit.Test;

import com.contentvault.model.ContentFormat;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.idea.IdeaMenu;
import com.contentvault.view.screen.DuplicatesScreen;

/** From a first thought to a sorted idea: quick capture, the inbox, the new idea form and templates. */
public class CaptureTest extends ViewTestBase {

    private static final String CAPTURE_BOX = "One idea per line. Ctrl+Enter saves them all.";

    // Quick capture

    @Test
    public void everyLineBecomesAnIdea() {
        show(Page.CAPTURE);
        text(CAPTURE_BOX).setText("A day without a phone\n\n  Why I moved my desk  \n");
        click(find(window.getCurrent(), JButton.class, "No platform"));
        choose("YouTube");
        press((JComponent) text(CAPTURE_BOX), "ctrl ENTER");
        assertEquals("2 ideas saved to the inbox", toast());
        assertEquals("", text(CAPTURE_BOX).getText());
        assertEquals("The first line is on top", List.of("A day without a phone", "Why I moved my desk"),
                model().getColumn(IdeaStatus.INBOX).stream().map(Idea::getTitle).toList());
        assertEquals(Platform.YOUTUBE, model().getIdeas().get(0).getPlatform());
        assertTrue(isShown("A day without a phone"));
    }

    @Test
    public void theFirstLineCanBeTheTitle() {
        show(Page.CAPTURE);
        click("First line is the title");
        text(CAPTURE_BOX).setText("A day without a phone\nStart with the alarm clock.\nEnd with the evening.");
        click("Save to inbox");
        assertEquals(1, model().getIdeas().size());
        assertEquals("Start with the alarm clock.\nEnd with the evening.", model().getIdeas().get(0).getDescription());
    }

    @Test
    public void nothingIsSavedFromAnEmptyBox() {
        show(Page.CAPTURE);
        click("Save to inbox");
        assertEquals("Write an idea first", toast());
        assertTrue(model().getIdeas().isEmpty());
    }

    @Test
    public void captureWorksOnTopOfEveryPage() {
        show(Page.INBOX);
        answer(() -> {
            text(CAPTURE_BOX).setText("Caught in passing");
            click("Save to inbox");
        });
        click("Quick capture");
        assertTrue(isShown("Caught in passing"));
    }

    // Inbox

    @Test
    public void sortingTheInboxOpensTheNextIdea() {
        Idea first = idea("Third in line");
        Idea second = idea("Second in line");
        Idea third = idea("First in line");
        show(Page.INBOX);
        assertEquals("First in line", text("Title").getText());
        assertTrue(isShown("3 ideas to sort"));

        text("Add a sentence or two while you still remember what you meant").setText("Typed in the inbox");
        choose("Priority", "High");
        click("Keep for later");
        assertEquals(IdeaStatus.BACKLOG, third.getStatus());
        assertEquals("Typed in the inbox", third.getDescription());
        assertEquals(Priority.HIGH, third.getPriority());
        assertEquals("Second in line", text("Title").getText());

        press(find(VaultRow.class, "Second in line"), "DELETE");
        assertTrue(second.isTrashed());
        assertEquals("Third in line", text("Title").getText());
        click(find(window.getCurrent(), JButton.class, "Archive"));
        assertTrue(first.isArchived());
        assertTrue(isShown("The inbox is empty"));

        click("Undo");
        assertEquals("Third in line", text("Title").getText());
    }

    @Test
    public void arrowsStepThroughTheInbox() {
        idea("Below");
        idea("Above");
        show(Page.INBOX);
        press(find(VaultRow.class, "Above"), "DOWN");
        assertEquals("Below", text("Title").getText());
        press(find(VaultRow.class, "Below"), "DOWN");
        assertEquals("Below", text("Title").getText());
        press(find(VaultRow.class, "Below"), "UP");
        assertEquals("Above", text("Title").getText());
    }

    // New idea

    @Test
    public void theNewIdeaFormExplainsWhatIsWrong() {
        answer(() -> {
            type("Due date", "31/31/2027");
            type("Effort in hours", "-2");
            click("Create idea");
            assertTrue(texts().contains("Title cannot be empty"));
            assertTrue(texts().contains("Effort cannot be negative"));
            assertTrue(model().getIdeas().isEmpty());

            type("Title", "Now it is complete");
            type("Due date", "2027-05-01");
            type("Effort in hours", "2");
            choose("Status", "Backlog");
            click("Create idea");
        });
        click("New idea");
        Idea idea = model().getIdeas().get(0);
        assertEquals(LocalDate.of(2027, 5, 1), idea.getDueDate());
        assertEquals(IdeaStatus.BACKLOG, idea.getStatus());
        assertEquals("CV-1 created", toast());
        click(find(window.getLayeredPane(), JButton.class, "Open"));
        assertTrue(window.shows(idea));
    }

    @Test
    public void cancelCreatesNothing() {
        answer(() -> {
            type("Title", "Never mind");
            click("Cancel");
        });
        click("New idea");
        assertTrue(model().getIdeas().isEmpty());
    }

    @Test
    public void aSimilarTitleGivesAWarning() {
        Idea existing = idea("How I plan a week of videos");
        answer(() -> {
            type("Title", "How I plan my week of videos");
            waitUntil("the warning appears", () -> texts().contains("You may have this already"));
            click("CV-1  How I plan a week of videos  (Inbox)");
        });
        click("New idea");
        assertTrue(window.shows(existing));
        assertEquals(1, model().getIdeas().size());
    }

    @Test
    public void quickChangesDoNotLoseOtherTexts() {
        Idea idea = idea("Edit me", details -> {
            details.setScript("A long script");
            details.setEffortHours(3);
        });
        answer(() -> {
            type("Title", "Edited");
            type("Effort in hours", "");
            click("Save changes");
        });
        chooseFromMenu(IdeaMenu.create(window, idea), "Edit details…");
        assertEquals("Edited", idea.getTitle());
        assertNull(idea.getEffortHours());
        assertEquals("A long script", idea.getScript());
        click("Undo");
        assertEquals("Edit me", idea.getTitle());
    }

    // Templates

    @Test
    public void aGoodIdeaBecomesATemplate() {
        Idea idea = idea("Review of a microphone", details -> {
            details.setOutline("1. First sound\n2. Price");
            details.setFormat(ContentFormat.LONG_VIDEO);
            details.setDueDate(LocalDate.of(2027, 1, 5));
        });
        answer(() -> {
            type("Name", "Review");
            click("Save template");
        });
        chooseFromMenu(IdeaMenu.create(window, idea), "Save as template…");

        answer(() -> {
            type("Title", "Review of a lamp");
            choose("Start from a template", "Review");
            assertEquals("The title stays as typed", "Review of a lamp", field(dialog(), javax.swing.JTextField.class, "Title").getText());
            click("Create idea");
        });
        click("New idea");
        Idea made = model().getIdeas().get(1);
        assertEquals("1. First sound\n2. Price", made.getOutline());
        assertEquals(ContentFormat.LONG_VIDEO, made.getFormat());
        assertNull("Dates do not belong to a template", made.getDueDate());

        show(Page.SETTINGS);
        click(find(VaultRow.class, "Templates"));
        answer("Cancel");
        click(find(VaultRow.class, "New idea from Review"));
        answer("Delete template");
        click("Delete Review");
        assertTrue(model().getTemplates().isEmpty());
        assertEquals(2, model().getIdeas().size());
    }

    // Duplicates

    @Test
    public void extraCopiesCanBeCleanedUp() {
        Idea first = idea("Five ways to save time");
        Idea copy = idea("Five ways to save time!");
        idea("Something different");
        window.open(new DuplicatesScreen(window));
        settle();
        assertTrue(isShown("1 group"));
        click("Move CV-2 to the trash");
        assertTrue(copy.isTrashed());
        assertFalse(first.isTrashed());
        assertTrue(isShown("No duplicates found"));
        assertEquals(List.of(first), app.ideas().findColumn(IdeaStatus.INBOX, new com.contentvault.model.IdeaFilter()).stream()
                .filter(idea -> idea.getTitle().startsWith("Five")).toList());
    }
}
