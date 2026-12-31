package com.contentvault.view.settings;

import javax.swing.JPanel;
import javax.swing.JTextField;

import com.contentvault.model.Member;
import com.contentvault.model.Role;
import com.contentvault.util.ValidationException;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;

/** The open workspace: its name and who may use it. */
class WorkspaceSection extends SettingsSection {

    private static final long serialVersionUID = 1L;

    private final JTextField name = Fields.text("Workspace name");
    private final Form nameForm = new Form();
    private final JPanel members = Panels.column(0);
    private final JTextField email = Fields.text("name@example.com");
    private final ChoiceField<Role> role = ChoiceField.of(Role.class, "Role", false);
    private final Form memberForm = new Form();
    private final boolean owner;

    WorkspaceSection(MainFrame window) {
        super(window, "Workspace", "Every workspace has its own ideas, files, labels and members. Switch between them at the top of the sidebar.");
        owner = app.getModel().getWorkspace().getRole() == Role.OWNER;
        name.setEnabled(owner);
        name.addActionListener(event -> rename());
        nameForm.add("name", "Name", name);
        if (owner) {
            nameForm.addFull(Panels.wrap(0, Buttons.secondary("Save name", null, this::rename)));
        }
        add(nameForm);
        add(Panels.column(8, Texts.heading("Members"), members));
        if (owner) {
            role.setValue(Role.EDITOR);
            email.addActionListener(event -> addMember());
            memberForm.addPair("email", "Add someone with an account on this computer", email, "role", "Role", role)
                    .addFull(Panels.wrap(0, Buttons.secondary("Add member", "plus", this::addMember)));
            add(memberForm);
        }
        add(Texts.muted("Editors can change everything except members. Viewers can only read."));
    }

    @Override
    void refresh() {
        if (!name.isFocusOwner()) {
            name.setText(app.getModel().getWorkspace().getName());
        }
        members.removeAll();
        for (Member member : app.workspaces().getMembers()) {
            VaultRow row = new VaultRow(member.name(), null);
            boolean self = member.userId() == app.getUser().getId();
            row.add(Panels.column(1, Texts.body(self ? member.name() + " (you)" : member.name()), Texts.muted(member.email())), RowLayout.GROW);
            if (owner) {
                ChoiceField<Role> choice = ChoiceField.of(Role.class, "Role", false).flat();
                choice.setValue(member.role());
                choice.onChange(value -> {
                    if (!window.run(() -> app.workspaces().changeRole(member, value))) {
                        choice.setValue(member.role());
                    } else if (self) {
                        window.rebuild(com.contentvault.view.Page.SETTINGS); // Their own rights changed.
                    } else {
                        refresh();
                    }
                });
                row.add(choice);
                if (!self) {
                    row.add(Buttons.icon("x", "Remove " + member.name(), () -> remove(member)));
                }
            } else {
                row.add(Texts.muted(member.role().getLabel()));
            }
            members.add(row);
        }
        revalidate();
        repaint();
    }

    private void remove(Member member) {
        if (Dialogs.confirm(window, "Remove this member?", member.name() + " will no longer see this workspace. Their work stays in it.", "Remove member")
                && window.run(() -> app.workspaces().removeMember(member))) {
            refresh();
        }
    }

    private void rename() {
        attempt(nameForm, () -> {
            app.workspaces().rename(name.getText());
            window.toast("Workspace renamed");
        });
    }

    private void addMember() {
        attempt(memberForm, () -> {
            app.workspaces().addMember(email.getText(), role.getValue());
            email.setText("");
            refresh();
        });
    }

    private void attempt(Form form, Runnable action) {
        form.clearErrors();
        window.run(() -> {
            try {
                action.run();
            } catch (ValidationException problem) {
                form.showErrors(problem);
            }
        });
    }
}
