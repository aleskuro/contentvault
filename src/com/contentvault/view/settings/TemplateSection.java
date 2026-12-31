package com.contentvault.view.settings;

import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.IdeaTemplate;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.dialog.TemplateDialog;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** The templates that new ideas can start from. */
class TemplateSection extends SettingsSection {

    private static final long serialVersionUID = 1L;

    private final JPanel rows = Panels.column(0);

    TemplateSection(MainFrame window) {
        super(window, "Templates", "Click a template to start a new idea from it. To make one, open an idea and choose \"Save as template\" in its menu.");
        add(rows);
    }

    @Override
    void refresh() {
        List<IdeaTemplate> templates = app.getModel().getTemplates();
        rows.removeAll();
        if (templates.isEmpty()) {
            rows.add(new EmptyState("layout-template", "No templates yet", "Save the outline, audience and format of a good idea to use them again."));
        }
        for (IdeaTemplate template : templates) {
            VaultRow row = new VaultRow("New idea from " + template.getName(), () -> window.newIdea(app.ideas().draftFrom(template)));
            row.add(new JLabel(Icons.get("layout-template", 16, Theme.color("muted"))));
            row.add(Panels.column(1, Texts.body(template.getName()), Texts.muted(template.getDescription())), RowLayout.GROW);
            if (canEdit()) {
                row.add(Panels.row(0,
                        Buttons.icon("pencil", "Edit " + template.getName(), () -> TemplateDialog.rename(window, template).open()),
                        Buttons.icon("trash-2", "Delete " + template.getName(), () -> delete(template))));
            }
            rows.add(row);
        }
        revalidate();
        repaint();
    }

    private void delete(IdeaTemplate template) {
        if (Dialogs.confirm(window, "Delete this template?", "Ideas that were made from \"" + template.getName() + "\" stay.", "Delete template")) {
            window.run(() -> app.ideas().deleteTemplate(template));
        }
    }
}
