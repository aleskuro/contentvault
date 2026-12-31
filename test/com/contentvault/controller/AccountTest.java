package com.contentvault.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.contentvault.data.DataAccessException;
import com.contentvault.model.Idea;
import com.contentvault.model.Member;
import com.contentvault.model.Role;
import com.contentvault.model.User;
import com.contentvault.model.Workspace;
import com.contentvault.util.AccessDeniedException;
import com.contentvault.util.ValidationException;

/** Accounts, workspaces, roles and keeping workspaces apart. */
public class AccountTest extends VaultTestBase {

    @Test
    public void registerSignOutAndSignIn() {
        app.auth().register("Asha Karki", " Asha@Example.com ", "password1", "password1");
        assertEquals("Asha's workspace", model().getWorkspace().getName());
        idea("Mine");
        app.auth().signOut();
        assertNull(app.getUser());
        assertRejected("password", "do not match", () -> app.auth().signIn("asha@example.com", "wrong"));
        assertRejected("password", "do not match", () -> app.auth().signIn("nobody@example.com", "wrong"));
        app.auth().signIn("ASHA@example.com", "password1");
        assertEquals(1, model().getIdeas().size());
        assertEquals("asha@example.com", app.auth().getLastEmail());
    }

    @Test
    public void registrationProblemsAreExplained() {
        try {
            app.auth().register("", "maya", "short", "other");
        } catch (ValidationException problem) {
            assertEquals(List.of("name", "email", "password", "repeatPassword"), List.copyOf(problem.getErrors().keySet()));
        }
        assertRejected("email", "already exists", () -> app.auth().register("Maya", "MAYA@example.com", "password1", "password1"));
    }

    @Test
    public void tooManyWrongPasswordsLockTheAccountForAWhile() {
        for (int i = 0; i < 5; i++) {
            assertRejected("password", "do not match", () -> app.auth().signIn("nobody@example.com", "wrong"));
        }
        assertRejected("password", "Wait a minute", () -> app.auth().signIn("nobody@example.com", "wrong"));
    }

    @Test
    public void passwordAndNameCanBeChanged() {
        app.auth().register("Asha", "asha@example.com", "password1", "password1");
        assertRejected("currentPassword", "not your current", () -> app.auth().changePassword("nope", "password2", "password2"));
        app.auth().changePassword("password1", "password2", "password2");
        app.auth().changeName("Asha K");
        app.auth().signOut();
        app.auth().signIn("asha@example.com", "password2");
        assertEquals("Asha K", app.getUser().getName());
    }

    @Test
    public void workspacesAreKeptApart() {
        Idea first = idea("Private");
        User other = addUser("Bikash", "bikash@example.com");
        signInAs(other);
        assertTrue(model().getIdeas().isEmpty());
        assertEquals("Numbers start again in every workspace", "CV-1", idea("Other").getKey());
        assertNull(model().findIdea(first.getId()));
        assertTrue(app.search().search("private", SearchController.Mode.EVERYTHING, java.util.Set.of(), true).results().isEmpty());
        Workspace foreign = new Workspace();
        foreign.setId(1);
        assertRejected("workspace", "no longer have access", () -> app.workspaces().open(foreign));
    }

    @Test
    public void ownersManageMembers() {
        User other = addUser("Bikash", "bikash@example.com");
        assertRejected("email", "No account", () -> app.workspaces().addMember("who@example.com", Role.EDITOR));
        app.workspaces().addMember("Bikash@example.com", Role.VIEWER);
        assertRejected("email", "already a member", () -> app.workspaces().addMember("bikash@example.com", Role.EDITOR));
        Member me = app.workspaces().getMembers().get(0);
        assertRejected("role", "at least one owner", () -> app.workspaces().changeRole(me, Role.EDITOR));
        assertRejected("role", "at least one owner", () -> app.workspaces().removeMember(me));
        idea("Shared");

        Workspace shared = model().getWorkspace();
        signInAs(other);
        app.workspaces().open(shared);
        assertEquals(1, model().getIdeas().size());
        assertEquals(Role.VIEWER, model().getWorkspace().getRole());
        assertFailsWith(AccessDeniedException.class, () -> app.workspaces().rename("Taken over"));
        assertFailsWith(AccessDeniedException.class, () -> idea("Not allowed"));
    }

    @Test
    public void workspacesCanBeCreatedRenamedAndReopened() {
        Workspace second = app.workspaces().create("Client work");
        app.workspaces().open(second);
        app.workspaces().rename("Client A");
        assertRejected("name", "cannot be empty", () -> app.workspaces().rename(" "));
        restart();
        assertEquals("Client A", model().getWorkspace().getName());
        assertEquals(2, app.workspaces().getWorkspaces().size());
    }

    @Test
    public void aFailedTransactionSavesNothing() {
        assertFailsWith(DataAccessException.class, () -> app.getDatabase().inTransaction(() -> {
            app.saveSetting("test", "value");
            app.getDatabase().update("INSERT INTO ideas (title) VALUES (?)", "Incomplete row");
        }));
        assertEquals("none", app.getSetting("test", "none"));
    }
}
