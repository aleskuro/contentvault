package com.contentvault.controller;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.contentvault.model.User;
import com.contentvault.model.Workspace;
import com.contentvault.util.Passwords;
import com.contentvault.util.ValidationException;
import com.contentvault.util.Validator;

/** Creates accounts and signs people in and out. */
public class AuthController extends Controller {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(1);
    private static final String LAST_EMAIL = "last_email";

    /** Wrong passwords per email since the last success. */
    private final Map<String, Integer> failures = new HashMap<>();
    private final Map<String, LocalDateTime> lockedUntil = new HashMap<>();

    AuthController(AppContext app) {
        super(app);
    }

    /** Creates an account with its own workspace and signs in. */
    public void register(String name, String email, String password, String repeatedPassword) {
        Validator validator = new Validator();
        String cleanName = validator.required(name, "name", "Name", 80);
        String cleanEmail = validator.email(email, "email");
        validator.password(password, "password");
        validator.check(password.equals(repeatedPassword), "repeatPassword", "The two passwords do not match");
        validator.check(!validator.isValid() || app.getUserDao().findByEmail(cleanEmail) == null, "email",
                "An account with this email already exists. Sign in instead.");
        validator.throwIfInvalid();

        User user = new User();
        user.setName(cleanName);
        user.setEmail(cleanEmail);
        user.setPasswordHash(Passwords.hash(password));
        Workspace workspace = new Workspace();
        workspace.setName(user.getFirstName() + "'s workspace");
        inTransaction(() -> {
            app.getUserDao().insert(user);
            app.getUserDao().insertWorkspace(workspace, user.getId());
        });
        open(user);
    }

    public void signIn(String email, String password) {
        Validator validator = new Validator();
        String cleanEmail = validator.email(email, "email");
        validator.check(!password.isEmpty(), "password", "Enter your password");
        validator.throwIfInvalid();

        LocalDateTime locked = lockedUntil.get(cleanEmail);
        if (locked != null && locked.isAfter(LocalDateTime.now())) {
            throw new ValidationException("password", "Too many wrong passwords. Wait a minute and try again.");
        }
        User user = app.getUserDao().findByEmail(cleanEmail);
        if (user == null || !Passwords.matches(password, user.getPasswordHash())) {
            if (failures.merge(cleanEmail, 1, Integer::sum) >= MAX_ATTEMPTS) {
                lockedUntil.put(cleanEmail, LocalDateTime.now().plus(LOCK_TIME));
                failures.remove(cleanEmail);
            }
            throw new ValidationException("password", "That email and password do not match");
        }
        failures.remove(cleanEmail);
        open(user);
    }

    /** Opens the workspace that was used last time, or the first one. */
    private void open(User user) {
        app.setUser(user);
        app.saveSetting(LAST_EMAIL, user.getEmail());
        List<Workspace> workspaces = app.getUserDao().findWorkspaces(user.getId());
        if (workspaces.isEmpty()) { // Possible after being removed from every workspace.
            Workspace workspace = new Workspace();
            workspace.setName(user.getFirstName() + "'s workspace");
            inTransaction(() -> app.getUserDao().insertWorkspace(workspace, user.getId()));
            workspaces.add(workspace);
        }
        String lastId = app.getSetting("workspace." + user.getId(), "");
        Workspace chosen = workspaces.get(0);
        for (Workspace workspace : workspaces) {
            if (String.valueOf(workspace.getId()).equals(lastId)) {
                chosen = workspace;
            }
        }
        app.openWorkspace(chosen);
    }

    public void signOut() {
        app.setUser(null);
    }

    public String getLastEmail() {
        return app.getSetting(LAST_EMAIL, "");
    }

    public void changeName(String name) {
        Validator validator = new Validator();
        String cleanName = validator.required(name, "name", "Name", 80);
        validator.throwIfInvalid();
        User user = app.getUser();
        String before = user.getName();
        inTransaction(() -> {
            user.setName(cleanName);
            user.touch();
            app.getUserDao().update(user);
        }, () -> user.setName(before));
        model().fireChanged();
    }

    public void changePassword(String current, String next, String repeated) {
        Validator validator = new Validator();
        validator.check(Passwords.matches(current, app.getUser().getPasswordHash()), "currentPassword", "That is not your current password");
        validator.password(next, "newPassword");
        validator.check(next.equals(repeated), "repeatPassword", "The two passwords do not match");
        validator.throwIfInvalid();
        User user = app.getUser();
        String before = user.getPasswordHash();
        String hash = Passwords.hash(next);
        inTransaction(() -> {
            user.setPasswordHash(hash);
            user.touch();
            app.getUserDao().update(user);
        }, () -> user.setPasswordHash(before));
    }
}
