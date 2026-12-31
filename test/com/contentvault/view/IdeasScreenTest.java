package com.contentvault.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JTextField;

import org.junit.Before;
import org.junit.Test;

import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.SavedView;
import com.contentvault.model.Tag;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.idea.IdeaCard;
import com.contentvault.view.screen.IdeasScreen;

/** All Ideas: five views, filters, sorting, pages and bulk changes. */
public class IdeasScreenTest extends ViewTestBase {

    private static final int STATUS_COLUMN = 3;
    private static final int PLATFORM_COLUMN = 6;

    @Before
    public void openIdeas() {
        show(Page.IDEAS);
    }

    private IdeasScreen screen() {
        return (IdeasScreen) window.getCurrent();
    }

    /** The titles in the list view, from top to bottom. */
    private List<String> titles() {
        return findAll(screen(), VaultRow.class).stream().map(row -> nameOf(row).replaceFirst("^CV-\\d+ ", "")).toList();
    }

    private VaultRow row(Idea idea) {
        return find(VaultRow.class, idea.getKey() + " " + idea.getTitle());
    }

    private void tick(Idea... ideas) {
        for (Idea idea : ideas) {
            click(find(JCheckBox.class, "Select " + idea.getKey()));
        }
    }

    private IdeaCard card(Idea idea) {
        return findAll(screen(), IdeaCard.class).stream().filter(card -> card.getIdea() == idea).findFirst().orElseThrow();
    }

    private JTable table() {
        return findAll(screen(), JTable.class).get(0);
    }

    private void clickCell(int row, int column) {
        Rectangle cell = table().getCellRect(row, column, true);
        click(table(), cell.x + cell.width / 2, cell.y + cell.height / 2);
    }

    private void clickHeading(String name) {
        for (int i = 0; i < table().getColumnCount(); i++) {
            if (table().getColumnName(i).equals(name)) {
                Rectangle heading = table().getTableHeader().getHeaderRect(i);
                click(table().getTableHeader(), heading.x + 20, heading.height / 2);
                return;
            }
        }
        throw new AssertionError("No column " + name);
    }

    // Search, filters and pages

    @Test
    public void typingInTheSearchBoxNarrowsTheList() {
        idea("Film the harbour at night");
        idea("Write about slow mornings");
        settle();
        findAll(screen(), JTextField.class).get(0).setText("harb");
        waitUntil("the list is filtered", () -> titles().size() == 1);
        assertEquals(List.of("Film the harbour at night"), titles());
    }

    @Test
    public void severalValuesOfAFilterCanBeChosenInOneGo() {
        idea("Ready one", idea -> idea.setStatus(IdeaStatus.READY));
        idea("Published one", idea -> idea.setStatus(IdeaStatus.PUBLISHED));
        idea("Loose thought");
        settle();
        click("Status");
        choose("Ready");
        choose("Published");
        assertTrue("The list stays open for more", isListOpen());
        click(window.getRootPane(), 5, 700); // Outside the list.
        assertFalse(isListOpen());
        assertEquals(2, titles().size());
        click("Status: Ready +1");
        choose("Ready");
        click(window.getRootPane(), 5, 700);
        assertEquals(List.of("Published one"), titles());

        click("Clear");
        assertEquals(3, titles().size());
    }

    @Test
    public void aListClosesWithEscape() {
        click("Priority");
        press((JComponent) openList(), "ESCAPE");
        assertFalse(isListOpen());
    }

    @Test
    public void whenNothingMatchesTheFiltersCanBeCleared() {
        idea("Only one");
        window.openIdeas(filter -> filter.getPlatforms().add(Platform.PODCAST));
        settle();
        assertTrue(isShown("No ideas match"));
        click("Clear filters");
        assertEquals(List.of("Only one"), titles());
    }

    @Test
    public void longListsHavePages() {
        app.ideas().capture(IntStream.rangeClosed(1, 60).mapToObj(number -> "Idea number " + number).toList());
        settle();
        assertEquals(50, titles().size());
        assertTrue(isShown("1–50 of 60"));
        assertFalse(find(javax.swing.JButton.class, "Previous page").isEnabled());

        click("Next page");
        assertEquals(10, titles().size());
        assertTrue(isShown("51–60 of 60"));
        assertFalse(find(javax.swing.JButton.class, "Next page").isEnabled());

        click("50 per page");
        choose("25 per page");
        assertEquals(25, titles().size());
        createWindow();
        show(Page.IDEAS);
        assertEquals("The choice is kept", 25, titles().size());
    }

    @Test
    public void aFilterCanBeSavedAndOpenedFromTheSidebar() {
        idea("Podcast plan", idea -> idea.setPlatform(Platform.PODCAST));
        idea("Something else");
        IdeaFilter filter = new IdeaFilter();
        filter.getPlatforms().add(Platform.PODCAST);
        app.ideas().saveView(SavedView.Scope.IDEAS, "All podcasts", filter.toQuery());
        settle();
        click("All podcasts");
        assertEquals(List.of("Podcast plan"), titles());
    }

    // Table

    @Test
    public void headingsSortTheTable() {
        idea("Banana bread for beginners");
        idea("Apple pie in ten minutes");
        idea("Cherry season is short");
        settle();
        click("Table");
        clickHeading("Title");
        assertEquals("Apple pie in ten minutes", ((Idea) table().getValueAt(0, 0)).getTitle());
        clickHeading("Title");
        assertEquals("Cherry season is short", ((Idea) table().getValueAt(0, 0)).getTitle());
    }

    @Test
    public void cellsCanBeChangedInTheTable() {
        Idea idea = idea("Change me here");
        settle();
        click("Table");
        clickCell(0, STATUS_COLUMN);
        choose("Researching");
        assertEquals(IdeaStatus.RESEARCHING, idea.getStatus());

        clickCell(0, PLATFORM_COLUMN);
        choose("YouTube");
        assertEquals(Platform.YOUTUBE, idea.getPlatform());
        clickCell(0, PLATFORM_COLUMN);
        choose("No platform");
        assertNull(idea.getPlatform());

        restart();
        assertEquals(IdeaStatus.RESEARCHING, reloaded(idea).getStatus());
    }

    @Test
    public void theTableWorksWithTheKeyboard() {
        Idea first = idea("Older");
        Idea second = idea("Newer");
        settle();
        click("Table");
        table().setRowSelectionInterval(1, 1);
        press(table(), "SPACE");
        assertEquals(java.util.Set.of(first), screen().getSelected());
        press(table(), "ctrl A");
        assertEquals(java.util.Set.of(first, second), screen().getSelected());
        press(table(), "ENTER");
        assertTrue(window.shows(first));
    }

    // Selecting and changing many

    @Test
    public void tickedIdeasCanBeChangedTogether() {
        Tag tag = app.organization().add(named(new Tag(), "evergreen"));
        Category category = app.organization().add(named(new Category(), "Guides"));
        Idea a = idea("One");
        Idea b = idea("Two");
        Idea c = idea("Three");
        settle();
        tick(a, b);
        clickBulk("Status");
        choose("Developing");
        clickBulk("Add tag");
        choose("evergreen");
        clickBulk("Category");
        choose("Guides");
        clickBulk("Due date");
        click(LocalDate.now().toString());
        assertEquals("Changed 2 ideas", toast());
        for (Idea idea : List.of(a, b)) {
            assertEquals(IdeaStatus.DEVELOPING, idea.getStatus());
            assertEquals(List.of(tag), idea.getTags());
            assertEquals(category, idea.getCategory());
            assertEquals(LocalDate.now(), idea.getDueDate());
        }
        assertEquals(IdeaStatus.INBOX, c.getStatus());

        click("Undo");
        assertNull(a.getDueDate());
        assertNull(b.getDueDate());
        assertEquals("Only the last step is taken back", category, a.getCategory());
    }

    /** The bar repeats some names of the filter bar above it, so this looks for the lowest button. */
    private void clickBulk(String name) {
        List<javax.swing.JButton> buttons = findAll(screen(), javax.swing.JButton.class).stream().filter(button -> name.equals(button.getText())).toList();
        click(buttons.get(buttons.size() - 1));
    }

    private static <L extends com.contentvault.model.Label> L named(L label, String name) {
        label.setName(name);
        return label;
    }

    @Test
    public void addingToACollectionOffersNoUndoForSomethingElse() {
        ContentCollection collection = app.organization().add(named(new ContentCollection(), "Best of"));
        Idea a = idea("One");
        window.changeStatus(a, IdeaStatus.READY);
        settle();
        tick(a);
        clickBulk("Collection");
        choose("Best of");
        assertEquals(List.of(a), collection.getIdeas());
        assertEquals("Added to Best of", toast());
        assertNull(findOrNull(window.getLayeredPane(), javax.swing.JButton.class, "Undo"));
    }

    @Test
    public void deleteAndDuplicateWorkOnTickedIdeas() {
        Idea a = idea("Copy me");
        Idea b = idea("Throw me away");
        settle();
        tick(a);
        press(row(a), "ctrl D");
        assertEquals(3, model().getIdeas().size());
        assertEquals("Copy me (copy)", model().getIdeas().get(2).getTitle());
        tick(a, b);
        press(row(b), "DELETE");
        assertTrue(b.isTrashed());
        assertFalse(a.isTrashed());
    }

    @Test
    public void theSelectionStaysWhenTheViewChanges() {
        Idea a = idea("Keep me ticked");
        settle();
        tick(a);
        click("Grid");
        assertTrue(find(JCheckBox.class, "Select CV-1").isSelected());
        assertTrue(isShown("1 selected"));
        click("Clear");
        assertFalse(find(JCheckBox.class, "Select CV-1").isSelected());
        assertFalse(isShown("0 selected"));
    }

    // Board

    @Test
    public void aCardCanBeDraggedToAnotherColumn() {
        Idea idea = idea("On the move");
        Idea there = idea("Already there", other -> other.setStatus(IdeaStatus.RESEARCHING));
        settle();
        click("Board");
        drag(card(idea), card(there), 60, card(there).getHeight() - 5);
        assertEquals(IdeaStatus.RESEARCHING, idea.getStatus());
        assertEquals(List.of(there, idea), model().getColumn(IdeaStatus.RESEARCHING));
        assertEquals("CV-1 moved to Researching", toast());

        restart();
        assertEquals("Already there", model().getColumn(IdeaStatus.RESEARCHING).get(0).getTitle());
        assertEquals("On the move", model().getColumn(IdeaStatus.RESEARCHING).get(1).getTitle());
    }

    @Test
    public void cardsCanBePutInADifferentOrder() {
        Idea bottom = idea("Bottom");
        Idea middle = idea("Middle");
        Idea top = idea("Top");
        settle();
        click("Board");
        assertEquals(List.of(top, middle, bottom), model().getColumn(IdeaStatus.INBOX));
        drag(card(bottom), card(top), 60, 5);
        assertEquals(List.of(bottom, top, middle), model().getColumn(IdeaStatus.INBOX));
        drag(card(bottom), card(middle), 60, 5);
        assertEquals(List.of(top, bottom, middle), model().getColumn(IdeaStatus.INBOX));
        window.undo();
        assertEquals(List.of(bottom, top, middle), model().getColumn(IdeaStatus.INBOX));
    }

    @Test
    public void droppingACardInItsOwnPlaceChangesNothing() {
        idea("Below");
        Idea idea = idea("Stay here");
        settle();
        click("Board");
        var before = window.latestChange();
        drag(card(idea), card(idea), 40, 10);
        assertEquals(before, window.latestChange());
        assertFalse("A drag is not a click", window.shows(idea));
        click(card(idea));
        assertTrue(window.shows(idea));
    }

    @Test
    public void escapeStopsADrag() {
        Idea idea = idea("Changed my mind");
        Idea there = idea("Somewhere else", other -> other.setStatus(IdeaStatus.BACKLOG));
        settle();
        click("Board");
        startDrag(card(idea), card(there), 60, 10);
        java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().dispatchEvent(
                new KeyEvent(window, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_ESCAPE, KeyEvent.CHAR_UNDEFINED));
        drag(card(there), card(there), 40, 12); // Lets go of the mouse button.
        assertEquals(IdeaStatus.INBOX, idea.getStatus());
    }

    @Test
    public void theBoardFollowsTheFilters() {
        Idea shown = idea("Urgent one", idea -> idea.setPriority(Priority.URGENT));
        idea("Quiet one");
        settle();
        click("Board");
        assertEquals(2, findAll(screen(), IdeaCard.class).size());
        click("Priority");
        choose("Urgent");
        assertEquals(List.of(shown), findAll(screen(), IdeaCard.class).stream().map(IdeaCard::getIdea).toList());
    }

    @Test
    public void theChosenViewIsRemembered() {
        idea("Anything");
        click("Grid");
        createWindow();
        show(Page.IDEAS);
        assertEquals(1, findAll(screen(), IdeaCard.class).size());
        assertTrue(find(javax.swing.JToggleButton.class, "Grid").isSelected());
    }
}
