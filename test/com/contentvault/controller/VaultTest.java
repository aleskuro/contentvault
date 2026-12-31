package com.contentvault.controller;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

import com.contentvault.model.Idea;
import com.contentvault.model.Role;
import com.contentvault.model.User;
import com.contentvault.model.VaultModel;
import com.contentvault.model.Workspace;
import com.contentvault.util.ValidationException;

/** Opens a real database in a temporary folder for every test. */
public abstract class VaultTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    protected AppContext app;

    @Before
    public void openVault() {
        app = new AppContext(folder.getRoot().toPath().resolve("vault"));
        signInAs(addUser("Maya Rai", "maya@example.com"));
    }

    @After
    public void closeVault() {
        app.close();
    }

    protected VaultModel model() {
        return app.getModel();
    }

    /** Skips the slow password hash. AuthControllerTest covers real sign-ins. */
    protected User addUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash("none");
        app.getUserDao().insert(user);
        Workspace workspace = new Workspace();
        workspace.setName(name + "'s workspace");
        app.getUserDao().insertWorkspace(workspace, user.getId());
        return user;
    }

    protected void signInAs(User user) {
        app.setUser(user);
        app.openWorkspace(app.getUserDao().findWorkspaces(user.getId()).get(0));
    }

    /** Closes the program and starts it again, so only saved data is left. */
    protected void restart() {
        String email = app.getUser().getEmail();
        int workspaceId = model().getWorkspace().getId();
        Path path = app.getFolder();
        app.close();
        app = new AppContext(path);
        app.setUser(app.getUserDao().findByEmail(email));
        for (Workspace workspace : app.getUserDao().findWorkspaces(app.getUser().getId())) {
            if (workspace.getId() == workspaceId) {
                app.openWorkspace(workspace);
            }
        }
    }

    protected Idea idea(String title) {
        return app.ideas().create(new Idea(title));
    }

    protected Idea idea(String title, Consumer<Idea> details) {
        Idea draft = new Idea(title);
        details.accept(draft);
        return app.ideas().create(draft);
    }

    /** The same idea after a restart. */
    protected Idea reloaded(Idea idea) {
        return model().findIdea(idea.getId());
    }

    protected void becomeViewer() {
        model().getWorkspace().setRole(Role.VIEWER);
    }

    protected Path file(String name, String content) throws IOException {
        Path path = folder.getRoot().toPath().resolve(name);
        Files.writeString(path, content);
        return path;
    }

    protected static void assertRejected(String field, String messagePart, Runnable action) {
        try {
            action.run();
        } catch (ValidationException problem) {
            String message = problem.getErrors().get(field);
            assertTrue("Got " + problem.getErrors(), message != null && message.contains(messagePart));
            return;
        }
        fail("Expected this to be rejected");
    }

    protected static void assertFailsWith(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException problem) {
            assertTrue("Got " + problem, type.isInstance(problem));
            return;
        }
        fail("Expected " + type.getSimpleName());
    }
}
