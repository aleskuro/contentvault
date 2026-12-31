package com.contentvault.view.workspace;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Idea;
import com.contentvault.model.VaultModel;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Picker;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;

/** Ideas connected to this one, and suggestions for more. */
public class RelatedTab extends IdeaTab {

    private static final long serialVersionUID = 1L;

    private final JPanel related = Panels.column(0);
    private final JPanel suggestions = Panels.column(0);
    private final JPanel suggestionSection;

    public RelatedTab(IdeaEditor editor) {
        super(editor);
        JButton[] link = new JButton[1];
        link[0] = Buttons.secondary("Link an idea", "link", () -> openPicker(link[0]));
        link[0].setVisible(editor.canEdit());
        add(IdeaEditor.section("Related ideas", "A link shows on both ideas.", link[0], related));
        suggestionSection = IdeaEditor.section("Suggestions", "They share tags, topics or words with this idea.", suggestions);
        add(suggestionSection);
    }

    @Override
    public void refresh() {
        Idea idea = editor.getIdea();
        related.removeAll();
        List<Idea> linked = VaultModel.withoutTrashed(editor.getApp().getModel().getRelatedIdeas(idea));
        if (linked.isEmpty()) {
            related.add(Panels.pad(Texts.muted("No related ideas yet."), 6, 0, 6, 0));
        }
        for (Idea other : linked) {
            related.add(row(other, Buttons.icon("unlink", "Remove the link", () -> run(() -> editor.getApp().ideas().unlink(idea, other)))));
        }
        suggestions.removeAll();
        List<Idea> suggested = editor.canEdit() ? editor.getApp().ideas().suggestRelated(idea) : List.of();
        for (Idea other : suggested) {
            suggestions.add(row(other, Buttons.quiet("Link", "plus", () -> run(() -> editor.getApp().ideas().link(idea, other)))));
        }
        suggestionSection.setVisible(!suggested.isEmpty());
    }

    private VaultRow row(Idea other, JButton action) {
        VaultRow row = new VaultRow(other.getTitle(), () -> editor.getWindow().openIdea(other));
        row.add(new JLabel(ShapeIcon.status(other.getStatus())));
        row.add(Texts.muted(other.getKey()));
        row.add(Texts.body(other.getTitle()), RowLayout.GROW);
        if (other.getCategory() != null) {
            row.add(Texts.muted(other.getCategory().getName()));
        }
        action.setVisible(editor.canEdit());
        row.add(action);
        return row;
    }

    private void run(Runnable action) {
        editor.getWindow().run(action);
    }

    private void openPicker(JButton anchor) {
        Idea idea = editor.getIdea();
        List<Idea> linked = editor.getApp().getModel().getRelatedIdeas(idea);
        List<Idea> choices = editor.getApp().getModel().getExistingIdeas().stream().filter(other -> other != idea && !linked.contains(other)).toList();
        if (choices.isEmpty()) {
            editor.getWindow().toast("There is no other idea to link");
            return;
        }
        new Picker<>(choices, Idea::getTitle, other -> ShapeIcon.status(other.getStatus()), List.of(), false)
                .onChange(chosen -> run(() -> editor.getApp().ideas().link(idea, chosen.get(0)))).open(anchor);
    }
}
