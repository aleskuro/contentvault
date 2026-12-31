package com.contentvault.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import org.junit.Before;
import org.junit.Test;

import com.contentvault.model.DraftField;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Role;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.VersionsDialog;

/** The page of one idea: automatic saving, properties, links and versions. */
public class IdeaScreenTest extends ViewTestBase {

    private static final String DESCRIPTION = "What is this idea about, in a few sentences?";
    private static final String SCRIPT = "Write the script or the full text";

    private Idea idea;

    @Before
    public void openIdea() {
        idea = idea("A tour of my desk");
        open(idea);
    }

    private void open(Idea shown) {
        window.openIdea(shown);
        settle();
        openTab("Overview");
    }

    private void openTab(String name) {
        JTabbedPane tabs = findAll(window.getCurrent(), JTabbedPane.class).get(0);
        tabs.setSelectedIndex(tabs.indexOfTab(name));
        settle();
    }

    /** The field for a property, by its name on the left. */
    private JTextField property(String name) {
        return (JTextField) text(name);
    }

    // Typing

    @Test
    public void textIsSavedWhileSomeoneTypes() {
        text(DESCRIPTION).setText("Show every cable. ");
        waitUntil("the description is saved", () -> !idea.getDescription().isEmpty());
        assertTrue(isShown("Saved"));
        assertEquals("The space stays for the next word", "Show every cable. ", text(DESCRIPTION).getText());
        restart();
        assertEquals("Show every cable.", reloaded(idea).getDescription().strip());
    }

    @Test
    public void leavingThePageSavesTheLastWords() {
        text(DESCRIPTION).setText("Typed a moment ago");
        click("All Ideas");
        assertEquals("Typed a moment ago", idea.getDescription());
    }

    @Test
    public void openingAnotherTabSavesToo() {
        text(DESCRIPTION).setText("Before the tab");
        openTab("Creative Development");
        assertEquals("Before the tab", idea.getDescription());
    }

    @Test
    public void anEmptyTitleIsNotSaved() {
        text("Title").setText("  ");
        leaveField(text("Title"));
        assertEquals("A tour of my desk", idea.getTitle());
        assertEquals("A tour of my desk", text("Title").getText());
    }

    @Test
    public void aChangeInTheTitleShowsEverywhere() {
        text("Title").setText("A tour of my studio");
        leaveField(text("Title"));
        show(Page.IDEAS);
        assertTrue(isShown("CV-1 A tour of my studio"));
        window.undo();
        settle();
        assertTrue(isShown("CV-1 A tour of my desk"));
    }

    @Test
    public void otherChangesDoNotDisturbTyping() {
        text(DESCRIPTION).setText("Half a sent");
        window.changeStatus(idea, IdeaStatus.READY);
        settle();
        assertEquals("Half a sent", text(DESCRIPTION).getText());
    }

    @Test
    public void linesOfAListAreSaved() {
        openTab("Creative Development");
        click("Add a point");
        text("One point per line").setText("Why the chair matters");
        window.getCurrent().leave();
        assertEquals(List.of("Why the chair matters"), idea.getTalkingPoints());

        app.ideas().update(idea, idea -> {
            idea.setHook("Old hook");
            idea.setAlternativeHooks(List.of("New hook"));
        });
        settle();
        click("Use as the main hook");
        assertEquals("New hook", idea.getHook());
        assertEquals(List.of("Old hook"), idea.getAlternativeHooks());
    }

    @Test
    public void theLengthOfTheTextsIsCounted() {
        app.ideas().update(idea, idea -> idea.setPlatform(Platform.TIKTOK));
        openTab("Creative Development");
        text(SCRIPT).setText("one two three four five six seven");
        assertTrue(isShown("7 words  ·  about 0:03 spoken"));
        text("The text that goes with the post").setText("Hello");
        assertTrue(isShown("5 of " + String.format("%,d", Platform.TIKTOK.getCaptionLimit()) + " for TikTok"));
    }

    // Properties

    @Test
    public void propertiesAreChosenFromLists() {
        choose("Status", "Developing");
        choose("Priority", "High");
        choose("Platform", "YouTube");
        choose("Format", "Long video");
        assertEquals(IdeaStatus.DEVELOPING, idea.getStatus());
        assertEquals(Priority.HIGH, idea.getPriority());
        assertEquals(Platform.YOUTUBE, idea.getPlatform());
        assertEquals("Long video", idea.getFormat().getLabel());
        choose("Platform", "No platform");
        assertNull(idea.getPlatform());
    }

    @Test
    public void categoriesAndTagsCanBeCreatedInTheList() {
        click(field(window.getCurrent(), JButton.class, "Category"));
        text("Search the list").setText("Studio");
        choose("Create \"Studio\"");
        assertEquals("Studio", idea.getCategory().getName());

        click(find(window.getCurrent(), JButton.class, "Add tags"));
        text("Search the list").setText("setup");
        choose("Create \"setup\"");
        text("Search the list").setText("behind the scenes");
        choose("Create \"behind the scenes\"");
        assertEquals(2, idea.getTags().size());
        press(openList(), "ESCAPE");
        click(find(window.getCurrent(), JButton.class, "Add to collection"));
        text("Search the list").setText("Best of the desk");
        choose("Create \"Best of the desk\"");
        assertEquals(List.of(idea), model().getCollections().get(0).getIdeas());
        restart();
        assertEquals(2, reloaded(idea).getTags().size());
        assertEquals("Studio", reloaded(idea).getCategory().getName());
    }

    @Test
    public void datesAndNumbersAreChecked() {
        property("Due date").setText("2027/3/5");
        property("Due date").postActionEvent();
        assertEquals(LocalDate.of(2027, 3, 5), idea.getDueDate());
        assertEquals("2027-03-05", property("Due date").getText());

        property("Due date").setText("soon");
        leaveField(property("Due date"));
        app.ideas().update(idea, idea -> idea.setPriority(Priority.LOW));
        settle();
        assertEquals(LocalDate.of(2027, 3, 5), idea.getDueDate());
        assertEquals("What was typed stays for correction", "soon", property("Due date").getText());
        assertTrue(property("Due date").getToolTipText().contains("2027-03-15"));

        property("Effort in hours").setText("-3");
        leaveField(property("Effort in hours"));
        assertNull(idea.getEffortHours());
        assertEquals("Effort cannot be negative", property("Effort in hours").getToolTipText());
        property("Effort in hours").setText("six");
        leaveField(property("Effort in hours"));
        assertEquals("Effort must be a whole number of hours, like 4", property("Effort in hours").getToolTipText());
        property("Effort in hours").setText("6");
        leaveField(property("Effort in hours"));
        assertEquals(Integer.valueOf(6), idea.getEffortHours());

        property("Publication time").setText("9:15");
        leaveField(property("Publication time"));
        assertEquals("Choose a publication date before setting a time", property("Publication time").getToolTipText());
        property("Publication date").setText("2027-04-01");
        leaveField(property("Publication date"));
        leaveField(property("Publication time"));
        assertEquals(LocalTime.of(9, 15), idea.getPublishTime());
    }

    @Test
    public void aDateCanBeChosenInTheSmallCalendar() {
        click(findAll(property("Publication date"), JButton.class).get(0));
        click("Next month");
        LocalDate day = LocalDate.now().withDayOfMonth(1).plusMonths(1).withDayOfMonth(12);
        click(day.toString());
        assertEquals(day, idea.getPublishDate());
        assertFalse(isListOpen());
        click(findAll(property("Publication date"), JButton.class).get(0));
        click(find(openList(), JButton.class, "Clear"));
        assertNull(idea.getPublishDate());
    }

    // Links, versions and history

    @Test
    public void theChecklistOpensTheTabWithTheMissingPart() {
        click(find(VaultRow.class, "Hook, missing"));
        assertEquals("Creative Development", currentTab());
        text("The first line people hear or read").setText("You are sitting wrong.");
        openTab("Overview");
        assertTrue(isShown("Hook, done"));
        assertTrue(isShown("1 of 9"));
    }

    private String currentTab() {
        JTabbedPane tabs = findAll(window.getCurrent(), JTabbedPane.class).get(0);
        return tabs.getTitleAt(tabs.getSelectedIndex());
    }

    @Test
    public void researchAndAssetsAreLinkedFromBothSides() {
        ResearchRecord source = new ResearchRecord();
        source.setTitle("Survey about desks");
        source.setKeyFindings(List.of("Half of them hide the cables"));
        ResearchRecord record = app.research().create(source);
        Resource text = new Resource();
        text.setTitle("Desk hook");
        text.setType(ResourceType.HOOK);
        text.setBody("Everyone lies about their desk.");
        Resource hook = app.library().create(text);
        openTab("Research");
        click("Link research");
        choose("Survey about desks");
        press(openList(), "ESCAPE");
        assertTrue(isShown("•  Half of them hide the cables"));
        openTab("Assets");
        click("From the library");
        choose("Desk hook");
        press(openList(), "ESCAPE");
        assertEquals(List.of(idea), model().getIdeasUsing(record));
        assertEquals(List.of(idea), model().getIdeasUsing(hook));

        click("Remove from this idea");
        assertTrue(model().getIdeasUsing(hook).isEmpty());
        openTab("Research");
        click(find(com.contentvault.view.component.Card.class, "Open Survey about desks"));
        assertEquals("Research Vault", window.getCurrent().getTitle());
    }

    @Test
    public void relatedIdeasShowOnBothPages() {
        Idea other = idea("Cables under the desk");
        settle();
        openTab("Related Ideas");
        click("Link an idea");
        choose("Cables under the desk");
        click(find(VaultRow.class, "Cables under the desk"));
        assertTrue(window.shows(other));
        openTab("Related Ideas");
        assertTrue(isShown("A tour of my desk"));
        click("Remove the link");
        assertTrue(model().getRelatedIdeas(idea).isEmpty());
    }

    @Test
    public void anOlderVersionCanComeBack() {
        openTab("Creative Development");
        text(SCRIPT).setText("The long first version");
        window.getCurrent().leave();
        VersionsDialog versions = new VersionsDialog(window, idea, DraftField.SCRIPT);
        versions.build();
        findAll(versions, JTextField.class).get(0).setText("Long");
        find(versions, JButton.class, "Save current text").doClick(0);
        versions.dispose();
        text(SCRIPT).setText("Short");
        window.getCurrent().leave();

        VersionsDialog later = new VersionsDialog(window, idea, DraftField.SCRIPT);
        later.build();
        find(later, JButton.class, "Restore").doClick(0);
        settle();
        assertEquals("The long first version", idea.getScript());
        assertEquals("The long first version", text(SCRIPT).getText());
        click("Undo");
        assertEquals("Short", text(SCRIPT).getText());
    }

    @Test
    public void theHistoryTellsWhatHappened() {
        choose("Status", "Ready");
        openTab("Activity History");
        assertTrue(findAll(window.getCurrent(), com.contentvault.view.component.WrappedText.class).stream()
                .anyMatch(line -> nameOf(line) != null && nameOf(line).contains("Ready")));
    }

    @Test
    public void aViewerCanReadButNotChange() {
        app.ideas().update(idea, idea -> idea.setTalkingPoints(List.of("A point")));
        model().getWorkspace().setRole(Role.VIEWER);
        createWindow();
        open(idea);
        assertFalse(text("Title").isEditable());
        assertFalse(text(DESCRIPTION).isEditable());
        assertFalse(property("Due date").isEnabled() && property("Due date").isEditable());
        assertFalse(field(window.getCurrent(), JButton.class, "Status").isEnabled());
        assertNull(findOrNull(window.getCurrent(), JButton.class, "Add tags"));
        openTab("Creative Development");
        assertFalse(text("One point per line").isEditable());
        assertNull(findOrNull(window.getCurrent(), JButton.class, "Add a point"));
        openTab("Related Ideas");
        assertNull(findOrNull(window.getCurrent(), JButton.class, "Link an idea"));
    }

    @Test
    public void ctrlDSavesFirstAndThenDuplicates() {
        text(DESCRIPTION).setText("Goes into the copy");
        press((javax.swing.JComponent) text(DESCRIPTION), "ctrl D");
        assertEquals("Goes into the copy", model().getIdeas().get(1).getDescription());
        click(find(window.getLayeredPane(), JButton.class, "Open"));
        assertTrue(window.shows(model().getIdeas().get(1)));
    }
}
