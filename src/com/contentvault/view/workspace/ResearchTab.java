package com.contentvault.view.workspace;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;

import com.contentvault.model.ResearchRecord;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.dialog.ResearchDialog;

/** Research records linked to the idea, with their key findings. */
public class ResearchTab extends IdeaTab {

    private static final long serialVersionUID = 1L;

    private final JPanel records = Panels.column(10);

    public ResearchTab(IdeaEditor editor) {
        super(editor);
        JButton[] link = new JButton[1];
        link[0] = Buttons.secondary("Link research", "link", () -> openPicker(link[0]));
        JPanel buttons = Panels.row(8, link[0], Buttons.secondary("New research", "plus", this::create));
        buttons.setVisible(editor.canEdit());
        add(IdeaEditor.section("Research", "Sources and findings behind this idea.", buttons, records));
    }

    @Override
    public void refresh() {
        records.removeAll();
        List<ResearchRecord> linked = com.contentvault.model.VaultModel.withoutTrashed(editor.getIdea().getResearch());
        if (linked.isEmpty()) {
            records.add(new EmptyState("flask-conical", "No research yet", "Link a record from the Research Vault or write down a new one."));
        }
        for (ResearchRecord record : linked) {
            records.add(createCard(record));
        }
    }

    private Card createCard(ResearchRecord record) {
        JPanel heading = Panels.with(new RowLayout(8));
        heading.add(Texts.strong(record.getTitle()), RowLayout.GROW);
        heading.add(Texts.muted(record.getSource().isBlank() ? record.getType().getLabel() : record.getType().getLabel() + " · " + record.getSource()));
        if (editor.canEdit()) {
            heading.add(Buttons.icon("unlink", "Remove from this idea", () -> editor.update(idea -> idea.getResearch().remove(record))));
        }
        Card card = new Card(new ColumnLayout(5), heading);
        if (!record.getDescription().isBlank()) {
            card.add(WrappedText.muted(record.getDescription()));
        }
        for (String finding : record.getKeyFindings()) {
            card.add(WrappedText.body("•  " + finding));
        }
        card.onClick("Open " + record.getTitle(), () -> editor.getWindow().openResearch(record));
        return Panels.pad(card, 10, 14, 12, 8);
    }

    private void openPicker(JButton anchor) {
        List<ResearchRecord> choices = editor.getApp().getModel().getResearch().stream().filter(ResearchRecord::isActive).toList();
        if (choices.isEmpty()) {
            editor.getWindow().toast("The Research Vault is still empty. Create the first record here.");
            return;
        }
        new Picker<>(choices, ResearchRecord::getTitle, record -> null, editor.getIdea().getResearch(), true)
                .onChange(chosen -> editor.update(idea -> idea.setResearch(chosen))).open(anchor);
    }

    private void create() {
        ResearchDialog dialog = new ResearchDialog(editor.getWindow());
        if (dialog.open()) {
            editor.update(idea -> idea.getResearch().add(dialog.getCreated()));
        }
    }
}
