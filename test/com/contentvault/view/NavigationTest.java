package com.contentvault.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import javax.swing.JTextField;

import org.junit.Test;

import com.contentvault.controller.SampleData;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Role;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.screen.IdeaScreen;
import com.contentvault.view.screen.SearchScreen;

public class NavigationTest extends ViewTestBase {

    private void openEveryPage() {
        for (Page page : Page.values()) {
            click(page.getTitle());
            assertEquals(page.getTitle(), window.getCurrent().getTitle());
            assertTrue(find(javax.swing.JButton.class, page.getTitle()).isSelected());
        }
    }

    @Test
    public void everyPageOpensInAnEmptyWorkspace() {
        openEveryPage();
    }

    @Test
    public void everyPageOpensWithContent() {
        new SampleData(app).add();
        settle();
        openEveryPage();
    }

    @Test
    public void everyPageOpensForSomeoneWhoMayOnlyRead() {
        new SampleData(app).add();
        model().getWorkspace().setRole(Role.VIEWER);
        createWindow();
        openEveryPage();
    }

    @Test
    public void backReturnsToThePageBefore() {
        Idea idea = idea("Record a walk through the studio");
        show(Page.IDEAS);
        click(find(VaultRow.class, "CV-1 Record a walk through the studio"));
        assertTrue(window.shows(idea));

        click("Back (Alt+Left)");
        assertEquals("All Ideas", window.getCurrent().getTitle());
    }

    @Test
    public void searchIsHighlightedWhileItIsOpen() {
        show(Page.IDEAS);
        click("Search");
        assertTrue(window.getCurrent() instanceof SearchScreen);
        assertTrue(find(javax.swing.JButton.class, "Search").isSelected());
        assertFalse(find(javax.swing.JButton.class, "All Ideas").isSelected());
    }

    @Test
    public void aDeletedIdeaClosesItsPage() {
        Idea idea = idea("Not for long");
        show(Page.IDEAS);
        window.openIdea(idea);
        settle();
        window.moveToTrash(List.of(idea));
        settle();
        assertEquals("All Ideas", window.getCurrent().getTitle());

        click("Undo");
        assertFalse(idea.isTrashed());
        assertEquals("Undone: Moved \"Not for long\" to the trash", toast());
    }

    @Test
    public void undoInAMessageOnlyTakesBackItsOwnChange() {
        Idea first = idea("First");
        Idea second = idea("Second");
        window.changeStatus(first, IdeaStatus.READY);
        app.ideas().update(second, idea -> idea.setNotes("Written after the message appeared"));
        settle();

        click("Undo");
        assertEquals(IdeaStatus.READY, first.getStatus());
        assertEquals("Written after the message appeared", second.getNotes());
        assertTrue(toast().startsWith("Something else changed"));
    }

    @Test
    public void thereIsNoUndoButtonWithoutAChange() {
        Idea idea = idea("The same as before");
        window.runWithUndo("Saved", () -> app.ideas().update(idea, same -> same.setTitle("The same as before")));
        assertEquals("Saved", toast());
        assertEquals(null, findOrNull(window.getLayeredPane(), javax.swing.JButton.class, "Undo"));
    }

    @Test
    public void ideasCanBeWrittenDownOnTheHomePage() {
        JTextField box = findAll(window.getCurrent(), JTextField.class).get(0);
        box.setText("Ask three listeners for a story");
        box.postActionEvent();
        settle();
        assertEquals("Ask three listeners for a story", model().getColumn(IdeaStatus.INBOX).get(0).getTitle());
        assertEquals("", box.getText());

        click("Open inbox");
        assertEquals("Idea Inbox", window.getCurrent().getTitle());
    }

    @Test
    public void anEmptyLineIsNotAnIdea() {
        findAll(window.getCurrent(), JTextField.class).get(0).postActionEvent();
        assertEquals("Write an idea first", toast());
        assertTrue(model().getIdeas().isEmpty());
    }

    @Test
    public void numbersOnTheDashboardOpenTheIdeasBehindThem() {
        idea("Almost there", idea -> idea.setStatus(IdeaStatus.READY));
        idea("Just a thought");
        show(Page.DASHBOARD);
        click(find(VaultRow.class, "Ready: 1"));
        assertEquals("All Ideas", window.getCurrent().getTitle());
        assertTrue(isShown("Almost there"));
        assertFalse(isShown("Just a thought"));
    }

    @Test
    public void openingAnIdeaPutsItOnTheHomePage() {
        Idea idea = idea("Read me again");
        window.openIdea(idea);
        settle();
        assertTrue(window.getCurrent() instanceof IdeaScreen);
        assertSame(idea, model().getRecentlyViewed().newestFirst().get(0));
    }

    @Test
    public void aTitleThatLooksLikeHtmlIsShownAsTyped() {
        idea("<html><b>Bold claim</b>");
        show(Page.IDEAS);
        assertTrue(isShown("<html><b>Bold claim</b>"));
        assertEquals(null, find(javax.swing.JLabel.class, "<html><b>Bold claim</b>").getClientProperty("html"));
        assertEquals(null, Buttons.secondary("<html>x", null, () -> { }).getClientProperty("html"));
    }
}
