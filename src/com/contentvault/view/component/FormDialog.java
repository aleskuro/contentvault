package com.contentvault.view.component;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import com.contentvault.data.DataAccessException;
import com.contentvault.util.AccessDeniedException;
import com.contentvault.util.ValidationException;
import com.contentvault.view.theme.Theme;

/** A window with a form, a button that saves it and a button that closes it. */
public class FormDialog extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final int TALLEST = 640;

    /** Shows a dialog and waits until it is closed. */
    private static Consumer<FormDialog> presenter = dialog -> dialog.setVisible(true);

    protected final Form form = new Form();
    private final int width;
    private final JButton submit;
    private final JButton cancel = Buttons.secondary("Cancel", null, this::dispose);
    private final transient Runnable action;
    private boolean saved;

    /**
     * @param width  width of the form in pixels
     * @param action saves the form. The window stays open when it throws a {@link ValidationException}
     */
    public FormDialog(Window owner, String title, int width, String submitText, Runnable action) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.width = width;
        this.action = action;
        submit = Buttons.primary(submitText, null, this::submit);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().setDefaultButton(submit);
        Fields.onKey(getRootPane(), "ESCAPE", this::dispose);
        Fields.onKey(getRootPane(), "ctrl ENTER", this::submit);
    }

    /** Lets tests answer the dialogs, so that no window appears and waits for someone. */
    public static void setPresenter(Consumer<FormDialog> newPresenter) { presenter = newPresenter; }

    public Form getForm() { return form; }

    public JButton getSubmitButton() { return submit; }

    /** Marks the action as one that cannot be taken back. */
    public FormDialog dangerous() {
        submit.putClientProperty("FlatLaf.styleClass", "danger");
        return this;
    }

    /** For windows that only have to be closed, not confirmed. */
    public FormDialog withoutCancel() {
        cancel.setVisible(false);
        return this;
    }

    /** Runs the action and closes the window if it worked. */
    public void submit() {
        try {
            action.run();
            saved = true;
            dispose();
        } catch (ValidationException problem) {
            form.showErrors(problem);
            resizeToFit();
        } catch (AccessDeniedException | DataAccessException problem) {
            form.showProblem(problem.getMessage());
            resizeToFit();
        }
    }

    /** Puts the parts together. Separate from showing, so the layout can be tested. */
    public FormDialog build() {
        Panels.pad(form, 18, 20, 18, 20);
        JScrollPane scroll = Panels.scroll(form);
        JPanel buttons = Panels.with(new RowLayout(8));
        buttons.add(leftButtons(), RowLayout.GROW);
        buttons.add(cancel);
        buttons.add(submit);
        Panels.pad(buttons, 12, 20, 12, 20);
        Panels.line(buttons, 1, 0, 0, 0);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.color("content"));
        content.add(scroll);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        resizeToFit();
        return this;
    }

    /** Extra buttons on the left, such as Delete. */
    protected JComponent leftButtons() {
        return Panels.row(8);
    }

    protected void resizeToFit() {
        if (!isDisplayable()) {
            addNotify();
        }
        form.setSize(width, 1);
        int height = FlowingLayout.heightFor(form, width);
        JComponent content = (JComponent) getContentPane();
        content.setPreferredSize(new Dimension(width, Math.min(TALLEST, height + 56)));
        pack();
        if (!isVisible()) {
            setLocationRelativeTo(getOwner());
        }
    }

    /** Shows the window and waits. Returns true when the form was saved. */
    public boolean open() {
        build();
        presenter.accept(this);
        return saved;
    }
}
