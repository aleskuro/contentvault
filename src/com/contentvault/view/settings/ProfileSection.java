package com.contentvault.view.settings;

import java.util.Arrays;
import java.util.concurrent.ExecutionException;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

import com.contentvault.util.ValidationException;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;

/** The name and password of the person who is signed in. */
class ProfileSection extends SettingsSection {

    private static final long serialVersionUID = 1L;

    private final JTextField name = Fields.text("Your name");
    private final Form nameForm = new Form();
    private final JPasswordField current = new JPasswordField();
    private final JPasswordField next = new JPasswordField();
    private final JPasswordField repeated = new JPasswordField();
    private final Form passwordForm = new Form();
    private final JButton changePassword = Buttons.secondary("Change password", null, this::changePassword);

    ProfileSection(MainFrame window) {
        super(window, "Profile", "Signed in as " + window.getApp().getUser().getEmail());
        name.setText(app.getUser().getName());
        name.addActionListener(event -> saveName());
        nameForm.add("name", "Name", name).addFull(Panels.wrap(0, Buttons.secondary("Save name", null, this::saveName)));
        add(nameForm);

        next.putClientProperty("JTextField.placeholderText", "8 or more characters, with a number");
        passwordForm.add("currentPassword", "Current password", current)
                .add("newPassword", "New password", next)
                .add("repeatPassword", "Repeat new password", repeated)
                .addFull(Panels.wrap(0, changePassword));
        repeated.addActionListener(event -> changePassword());
        add(Panels.pad(Panels.column(14, Texts.heading("Password"), passwordForm), 10, 0, 0, 0));
    }

    private void saveName() {
        nameForm.clearErrors();
        try {
            app.auth().changeName(name.getText());
            window.toast("Name saved");
        } catch (ValidationException problem) {
            nameForm.showErrors(problem);
        }
    }

    /** Checking a password is slow on purpose, so it runs in the background. */
    private void changePassword() {
        if (!changePassword.isEnabled()) {
            return;
        }
        passwordForm.clearErrors();
        changePassword.setEnabled(false);
        char[] old = current.getPassword();
        char[] wanted = next.getPassword();
        char[] again = repeated.getPassword();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                app.auth().changePassword(new String(old), new String(wanted), new String(again));
                return null;
            }

            @Override
            protected void done() {
                changePassword.setEnabled(true);
                Arrays.fill(old, ' ');
                Arrays.fill(wanted, ' ');
                Arrays.fill(again, ' ');
                try {
                    get();
                    current.setText("");
                    next.setText("");
                    repeated.setText("");
                    window.toast("Password changed");
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException problem) {
                    if (problem.getCause() instanceof ValidationException invalid) {
                        passwordForm.showErrors(invalid);
                    } else {
                        passwordForm.showProblem(problem.getCause().getMessage());
                    }
                }
            }
        }.execute();
    }
}
