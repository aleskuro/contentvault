package com.contentvault.view.workspace;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.DraftField;
import com.contentvault.model.Idea;
import com.contentvault.model.Platform;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.ListEditor;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.component.Texts;
import com.contentvault.view.dialog.VersionsDialog;
import com.contentvault.view.idea.IdeaFields;
import com.contentvault.view.theme.Theme;

/** The writing itself, from hook to call to action. */
public class CreativeTab extends IdeaTab {

    private static final long serialVersionUID = 1L;
    /** An unhurried speaking pace, for the length of a script. */
    private static final int WORDS_PER_MINUTE = 140;

    private final TextBox hook;
    private final TextBox script;
    private final TextBox caption;
    private final JLabel scriptLength = Texts.muted("");
    private final JLabel captionLength = Texts.muted("");

    public CreativeTab(IdeaEditor editor) {
        super(editor);
        hook = editor.textBox("The first line people hear or read", 2, Idea::getHook, Idea::setHook);
        script = editor.textBox("Write the script or the full text", 10, Idea::getScript, Idea::setScript);
        caption = editor.textBox("The text that goes with the post", 4, Idea::getCaption, Idea::setCaption);
        ListEditor hooks = new ListEditor("Another way to open", "Add a hook")
                .withAction("arrow-up", "Use as the main hook", this::useAsHook);
        ListEditor points = new ListEditor("One point per line", "Add a point");
        editor.connect(hooks, Idea::getAlternativeHooks, Idea::setAlternativeHooks);
        editor.connect(points, Idea::getTalkingPoints, Idea::setTalkingPoints);
        IdeaFields.setEnabled(editor.canEdit(), hooks, points);
        Fields.onType(script.getArea(), this::countWords);
        Fields.onType(caption.getArea(), this::countCaption);

        add(IdeaEditor.section("Hook", null, versions(DraftField.HOOK, null), hook));
        add(IdeaEditor.section("Alternative hooks", "The arrow swaps a line with the main hook.", hooks));
        add(IdeaEditor.section("Talking points", null, points));
        add(IdeaEditor.section("Content outline", null, versions(DraftField.OUTLINE, null),
                editor.textBox("The structure, step by step", 6, Idea::getOutline, Idea::setOutline)));
        add(IdeaEditor.section("Script", null, versions(DraftField.SCRIPT, scriptLength), script));
        add(IdeaEditor.section("Caption", null, versions(DraftField.CAPTION, captionLength), caption));
        add(IdeaEditor.section("Call to action", null, editor.textBox("What should people do next?", 2,
                Idea::getCallToAction, Idea::setCallToAction)));
    }

    private JPanel versions(DraftField field, JLabel length) {
        JButton button = Buttons.quiet("Versions", "history", () -> {
            editor.getAutosave().flush(); // A version should contain what is on the screen.
            new VersionsDialog(editor.getWindow(), editor.getIdea(), field).open();
        });
        button.setFont(Theme.font(Theme.SMALL));
        button.getAccessibleContext().setAccessibleName("Versions of the " + field.getLabel().toLowerCase());
        return length == null ? Panels.row(8, button) : Panels.row(8, length, button);
    }

    /** Swaps, so the old main hook is kept as an alternative. */
    private void useAsHook(String chosen) {
        editor.getAutosave().flush();
        editor.update(idea -> {
            List<String> others = new java.util.ArrayList<>(idea.getAlternativeHooks());
            int place = others.indexOf(chosen);
            if (place < 0) {
                return;
            }
            if (idea.getHook().isBlank()) {
                others.remove(place);
            } else {
                others.set(place, idea.getHook().trim());
            }
            idea.setHook(chosen);
            idea.setAlternativeHooks(others);
        });
    }

    private void countWords() {
        String text = script.getText().trim();
        int words = text.isEmpty() ? 0 : text.split("\\s+").length;
        int seconds = Math.round(words * 60f / WORDS_PER_MINUTE);
        scriptLength.setText(words == 0 ? "" : String.format("%,d words  ·  about %d:%02d spoken", words, seconds / 60, seconds % 60));
    }

    private void countCaption() {
        Platform platform = editor.getIdea().getPlatform();
        int length = caption.getText().codePointCount(0, caption.getText().length());
        int limit = platform == null ? 0 : platform.getCaptionLimit();
        if (limit == 0) {
            captionLength.setText(length == 0 ? "" : String.format("%,d characters", length));
        } else {
            captionLength.setText(String.format("%,d of %,d for %s", length, limit, platform.getLabel()));
        }
        captionLength.setForeground(Theme.color(limit > 0 && length > limit ? "danger" : "muted"));
    }

    @Override
    public void refresh() {
        countWords();
        countCaption();
    }
}
