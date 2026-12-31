package com.contentvault.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import javax.swing.JButton;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** The first window. A successful sign-in would show the main window, so that part belongs to the controller tests. */
public class LoginFrameTest extends ViewTestBase {

    private LoginFrame login;

    @Before
    public void openLogin() {
        login = new LoginFrame(app);
        login.addNotify();
        login.validate();
        use(login);
    }

    @After
    public void closeLogin() {
        login.dispose();
    }

    @Test
    public void newPeopleStartWithTheRegistrationForm() {
        assertTrue(texts().contains("Create your vault"));
        click("Sign in");
        assertTrue(texts().contains("Welcome back"));
        assertFalse(texts().contains("Repeat password"));
        click("Create an account");
        assertTrue(texts().contains("Repeat password"));
    }

    @Test
    public void everyMistakeIsExplainedNextToItsField() {
        type("Name", "");
        type("Email", "maya");
        type("Password", "short");
        type("Repeat password", "different");
        JButton create = find(JButton.class, "Create account");
        click(create);
        assertFalse("Not twice", create.isEnabled());
        waitUntil("the form was checked", create::isEnabled);
        assertTrue(texts().containsAll(List.of("Name cannot be empty", "Enter an email address like name@example.com",
                "Use at least 8 characters", "The two passwords do not match")));
        assertEquals("Create account", create.getText());
    }

    @Test
    public void anEmailCanOnlyBeUsedOnce() {
        type("Name", "Maya");
        type("Email", "MAYA@example.com ");
        type("Password", "correct horse 1");
        type("Repeat password", "correct horse 1");
        JButton create = find(JButton.class, "Create account");
        click(create);
        waitUntil("the form was checked", create::isEnabled);
        assertTrue(texts().contains("An account with this email already exists. Sign in instead."));
    }

    @Test
    public void aWrongPasswordDoesNotSayWhichPartIsWrong() {
        click("Sign in");
        type("Email", "nobody@example.com");
        type("Password", "whatever 1");
        JButton signIn = find(JButton.class, "Sign in");
        click(signIn);
        waitUntil("the form was checked", signIn::isEnabled);
        assertTrue(texts().contains("That email and password do not match"));
    }
}
