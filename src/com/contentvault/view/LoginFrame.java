package com.contentvault.view;

import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

import com.contentvault.controller.AppContext;
import com.contentvault.controller.SampleData;
import com.contentvault.util.ValidationException;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;
import com.formdev.flatlaf.extras.FlatSVGUtils;

/** The first window: sign in, or create an account. */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int FORM_WIDTH = 340;

    private final transient AppContext app;
    private final JTextField name = Fields.text("Your name");
    private final JTextField email = Fields.text("name@example.com");
    private final JPasswordField password = new JPasswordField();
    private final JPasswordField repeatPassword = new JPasswordField();
    private final JCheckBox samples = new JCheckBox("Start with a few sample ideas", true);
    private Form form;
    private JButton submit;
    private boolean registering;

    public LoginFrame(AppContext app) {
        super("Content Vault");
        this.app = app;
        setIconImages(FlatSVGUtils.createWindowIconImages("/com/contentvault/view/icons/logo.svg"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(560, 700);
        setLocationRelativeTo(null);
        email.setText(app.auth().getLastEmail());
        samples.setOpaque(false);
        showForm(email.getText().isEmpty());
    }

    /** Switches between signing in and creating an account. */
    private void showForm(boolean register) {
        registering = register;
        form = new Form();
        if (register) {
            form.add("name", "Name", name);
        }
        form.add("email", "Email", email);
        form.add("password", "Password", password);
        password.putClientProperty("JTextField.placeholderText", register ? "8 or more characters, with a number" : "");
        submit = Buttons.primary(register ? "Create account" : "Sign in", null, this::submit);
        if (register) {
            form.add("repeatPassword", "Repeat password", repeatPassword);
            form.addFull(samples);
        }
        form.addFull(Panels.pad(Panels.column(0, submit), 6, 0, 0, 0));
        getRootPane().setDefaultButton(submit);

        JLabel heading = Texts.title(register ? "Create your vault" : "Welcome back");
        JLabel text = Texts.secondary(register ? "Everything stays on this computer." : "Sign in to open your ideas.");
        JButton other = Buttons.link(register ? "Sign in" : "Create an account", () -> showForm(!registering));
        JPanel switchRow = Panels.row(5, Texts.secondary(register ? "Already have an account?" : "New here?"), other);

        JLabel logo = new JLabel(Icons.logo(40), SwingConstants.LEFT);
        JPanel box = new JPanel(new ColumnLayout(20)) {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Dimension getPreferredSize() {
                setSize(FORM_WIDTH, getHeight());
                return new java.awt.Dimension(FORM_WIDTH, super.getPreferredSize().height);
            }
        };
        box.setOpaque(false);
        box.add(logo);
        box.add(Panels.column(6, heading, text));
        box.add(form);
        box.add(switchRow);

        JPanel centre = new JPanel(new GridBagLayout());
        centre.setBackground(Theme.color("content"));
        centre.add(box);
        JPanel content = new JPanel(new BorderLayout());
        content.add(centre);
        setContentPane(content);
        revalidate();
        repaint();
        JTextField first = register ? name : email.getText().isEmpty() ? email : password;
        first.requestFocusInWindow();
    }

    /** Checking a password takes a moment on purpose, so it runs in the background. */
    private void submit() {
        form.clearErrors();
        String text = submit.getText();
        submit.setEnabled(false);
        submit.setText(registering ? "Creating your vault…" : "Signing in…");
        boolean isNew = registering;
        String typedName = name.getText();
        String typedEmail = email.getText();
        char[] typed = password.getPassword();
        char[] repeated = repeatPassword.getPassword();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                if (isNew) {
                    app.auth().register(typedName, typedEmail, new String(typed), new String(repeated));
                    if (samples.isSelected()) {
                        new SampleData(app).add();
                    }
                } else {
                    app.auth().signIn(typedEmail, new String(typed));
                }
                return null;
            }

            @Override
            protected void done() {
                Arrays.fill(typed, ' ');
                Arrays.fill(repeated, ' ');
                try {
                    get();
                    MainFrame window = new MainFrame(app);
                    window.setVisible(true);
                    if (isNew) {
                        window.toast("Your account is ready. Welcome to Content Vault, " + app.getUser().getFirstName() + "!");
                    }
                    dispose();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException problem) {
                    submit.setEnabled(true);
                    submit.setText(text);
                    if (problem.getCause() instanceof ValidationException invalid) {
                        form.showErrors(invalid);
                    } else {
                        form.showProblem(problem.getCause().getMessage());
                    }
                }
            }
        }.execute();
    }
}
