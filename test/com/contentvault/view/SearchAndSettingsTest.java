package com.contentvault.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JCheckBox;

import org.junit.Test;

import com.contentvault.model.Category;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Role;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.VaultRow;

/** Search, settings, the archive and the trash. */
public class SearchAndSettingsTest extends ViewTestBase {

    private List<String> results() {
        return findAll(window.getCurrent(), VaultRow.class).stream().map(ViewTestBase::nameOf).toList();
    }

    private void search(String text, String... expected) {
        findAll(window.getCurrent(), javax.swing.JTextField.class).get(0).setText(text);
        waitUntil("the results for \"" + text + "\" are shown", () -> Set.copyOf(results()).equals(Set.of(expected)));
    }

    // Search

    @Test
    public void searchFindsPartsOfWordsEverywhere() {
        Idea script = idea("Morning routine", idea -> idea.setScript("Then I water the plants."));
        idea("Something else");
        Tag tag = new Tag();
        tag.setName("houseplants");
        app.organization().add(tag);
        window.openSearch("");
        settle();
        search("plant", "Morning routine", "houseplants");
        assertTrue("It says where the word was found", isShown("Script:"));
        click(find(VaultRow.class, "Morning routine"));
        assertTrue(window.shows(script));
        click("Back (Alt+Left)");
        click(find(VaultRow.class, "houseplants"));
        assertEquals("All Ideas", window.getCurrent().getTitle());
        assertTrue(isShown("No ideas match"));
    }

    @Test
    public void datesAndBeginningsAreFoundWithBinarySearch() {
        idea("Paint the shelf");
        idea("Repaint the chair");
        idea("Dated", idea -> idea.setPublishDate(LocalDate.of(2027, 3, 15)));
        window.openSearch("paint");
        settle();
        assertEquals(2, results().size());
        click("Everything");
        choose("Title starts with");
        assertEquals(List.of("Paint the shelf"), results());
        assertTrue(findAll(window.getCurrent(), javax.swing.JLabel.class).stream().anyMatch(label -> label.getText() != null
                && label.getText().contains("binary search")));

        click("Title starts with");
        choose("Publication date");
        assertTrue(isShown("Enter a date"));
        search("2027-03-15", "Dated");
    }

    @Test
    public void theArchiveIsSearchedOnRequest() {
        idea("Old plan", idea -> idea.setStatus(IdeaStatus.ARCHIVED));
        window.openSearch("plan");
        settle();
        assertTrue(isShown("Nothing found"));
        click(find(JCheckBox.class, "Include the archive"));
        assertEquals(List.of("Old plan"), results());
    }

    @Test
    public void aSearchCanBeSavedAndDeleted() {
        idea("Podcast about sleep");
        window.openSearch("sleep");
        settle();
        answer(() -> {
            type("Name", "Rest");
            click("Save search");
        });
        click(find(window.getCurrent(), JButton.class, "Save search"));
        search("", "Saved search Rest");
        restart();
        window.openSearch("");
        settle();
        click(find(VaultRow.class, "Saved search Rest"));
        assertEquals(List.of("Podcast about sleep"), results());
        search("", "Saved search Rest");
        click("Delete saved search Rest");
        assertTrue(model().getSavedViews().isEmpty());
    }

    // Settings

    private void openSettings(String section) {
        show(Page.SETTINGS);
        click(find(VaultRow.class, section));
    }

    @Test
    public void categoriesAreManagedInOnePlace() {
        openSettings("Categories");
        for (String name : List.of("Guides", "Stories")) {
            answer(() -> {
                type("Name", name);
                click("Create category");
            });
            click("New category");
        }
        answer(() -> {
            type("Name", " guides ");
            click("Create category");
            assertTrue(texts().stream().anyMatch(text -> text != null && text.contains("already")));
            click("Cancel");
        });
        click("New category");
        Category guides = model().getCategories().get(0);
        Idea idea = idea("How to begin", details -> details.setCategory(guides));
        settle();
        assertTrue(isShown("1 idea"));

        click("Move Stories up");
        assertEquals("Stories", model().getCategories().get(0).getName());
        answer(() -> {
            type("Name", "Lessons");
            click("Save");
        });
        click("Edit Guides");
        assertEquals("Lessons", idea.getCategory().getName());

        answer("Cancel");
        click("Delete Lessons");
        assertEquals(guides, idea.getCategory());
        answer("Delete category");
        click("Delete Lessons");
        assertNull(idea.getCategory());
        restart();
        assertEquals(List.of("Stories"), model().getCategories().stream().map(Category::getName).toList());
    }

    @Test
    public void topicsHaveSubtopics() {
        openSettings("Topics");
        answer(() -> {
            type("Name", "Lighting");
            click("Create topic");
        });
        click("New topic");
        answer(() -> {
            type("Name", "Softboxes");
            choose("Belongs to", "Lighting");
            click("Create topic");
        });
        click("New topic");
        Topic softboxes = model().getTopics().stream().filter(Topic::isSubtopic).findFirst().orElseThrow();
        assertEquals("Lighting", softboxes.getParent().getName());
    }

    @Test
    public void membersAreAddedAndRemoved() {
        addUser("Jon Berg", "jon@example.com");
        openSettings("Workspace");
        text("name@example.com").setText("nobody@example.com");
        click("Add member");
        assertEquals(1, app.workspaces().getMembers().size());
        assertTrue(findAll(window.getCurrent(), Form.class).stream().anyMatch(form -> findAll(form, javax.swing.JLabel.class).stream()
                .anyMatch(label -> label.getText() != null && label.getText().contains("account"))));
        text("name@example.com").setText("jon@example.com");
        click("Add member");
        assertEquals(2, app.workspaces().getMembers().size());
        assertTrue(isShown("Jon Berg"));

        click(findAll(find(VaultRow.class, "Jon Berg"), JButton.class).get(0));
        choose("Viewer");
        assertEquals(Role.VIEWER, app.workspaces().getMembers().stream().filter(member -> member.name().equals("Jon Berg")).findFirst().orElseThrow().role());
        answer("Remove member");
        click("Remove Jon Berg");
        assertEquals(1, app.workspaces().getMembers().size());
    }

    @Test
    public void namesCannotBeEmpty() {
        openSettings("Profile");
        text("Your name").setText(" ");
        click("Save name");
        assertEquals("Maya Rai", app.getUser().getName());
        text("Your name").setText("Maya R.");
        click("Save name");
        assertEquals("Maya R.", app.getUser().getName());

        openSettings("Workspace");
        text("Workspace name").setText("Studio");
        click("Save name");
        assertEquals("Studio", model().getWorkspace().getName());
        assertTrue("The sidebar follows", findAll(window.getRootPane(), JButton.class).stream().anyMatch(button -> "Studio".equals(button.getText())
                || String.valueOf(nameOf(button)).contains("Studio")));
    }

    @Test
    public void aWrongPasswordIsExplained() {
        openSettings("Profile");
        JButton change = find(window.getCurrent(), JButton.class, "Change password");
        click(change);
        assertFalse(change.isEnabled());
        waitUntil("the password was checked", change::isEnabled);
        assertTrue(texts().contains("That is not your current password"));
    }

    // Archive and trash

    @Test
    public void archivedItemsComeBackToTheirOldColumn() {
        Idea idea = idea("Pause this", details -> details.setStatus(IdeaStatus.DEVELOPING));
        app.trash().archive(List.of(idea));
        show(Page.ARCHIVE);
        click(find(window.getCurrent(), JButton.class, "Take out of the archive"));
        assertEquals(IdeaStatus.DEVELOPING, idea.getStatus());
        assertTrue(isShown("The archive is empty"));
        click("Undo");
        assertTrue(idea.isArchived());
    }

    @Test
    public void theTrashAsksBeforeDeletingForever() {
        Idea keep = idea("Bring me back");
        Idea gone = idea("Gone for good");
        app.trash().moveToTrash(List.of(keep, gone));
        show(Page.TRASH);
        click(find(JCheckBox.class, "Select Bring me back"));
        click(findAll(window.getCurrent(), JButton.class).stream().filter(button -> "Restore".equals(button.getText())).findFirst().orElseThrow());
        assertFalse(keep.isTrashed());

        answer("Cancel");
        click("Empty trash");
        assertEquals(2, model().getIdeas().size());
        answer("Empty trash");
        click("Empty trash");
        assertEquals(List.of(keep), model().getIdeas());
        assertTrue(isShown("The trash is empty"));
        assertFalse(find(window.getCurrent(), JButton.class, "Empty trash").isEnabled());
    }
}
