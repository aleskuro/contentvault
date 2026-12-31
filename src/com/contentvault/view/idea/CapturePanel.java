package com.contentvault.view.idea;

import java.util.List;
import java.util.function.Consumer;

import javax.swing.JPanel;
import javax.swing.Timer;

import com.contentvault.model.Category;
import com.contentvault.model.Idea;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.Tag;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Switcher;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.component.Texts;

/** A box for writing down ideas quickly. Used on the Quick Capture page and in its window. */
public class CapturePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient MainFrame window;
    private final TextBox text = new TextBox("One idea per line. Ctrl+Enter saves them all.", 6);
    private final ChoiceField<Category> category;
    private final ChoiceField<Platform> platform = ChoiceField.of(Platform.class, "No platform", true);
    private final ChoiceField<Priority> priority = ChoiceField.of(Priority.class, "Priority", false);
    private final MultiField<Tag> tags;
    private final SimilarNotice similar;
    private boolean onePerLine = true;

    /** @param openExisting what clicking a similar idea does */
    public CapturePanel(MainFrame window, Consumer<Idea> openExisting) {
        super(new ColumnLayout(12));
        this.window = window;
        setOpaque(false);
        category = IdeaFields.category(window);
        tags = IdeaFields.tags(window).framed();
        priority.setValue(Priority.NONE);
        similar = new SimilarNotice(window, openExisting);
        Timer check = new Timer(300, event -> similar.check(currentTitle(), null));
        check.setRepeats(false);
        Fields.onType(text.getArea(), check::restart);

        Switcher<Boolean> mode = new Switcher<Boolean>(perLine -> onePerLine = perLine)
                .add(true, "One idea per line", null)
                .add(false, "First line is the title", null);
        mode.setValue(true);
        add(Panels.wrap(8, mode));
        add(text);
        add(similar);
        add(Panels.wrap(8, category, platform, priority, tags));
        add(Texts.muted("These details are added to every idea you save here. All of them are optional."));
    }

    public TextBox getTextBox() { return text; }

    /** The line being typed, or the first line when the rest is a description. */
    private String currentTitle() {
        String[] lines = text.getText().split("\n");
        return lines.length == 0 ? "" : onePerLine ? lines[lines.length - 1] : lines[0];
    }

    /** Saves the ideas and empties the box. Throws a validation problem when nothing was written. */
    public List<Idea> save() {
        String[] parts = text.getText().strip().split("\n", 2);
        List<String> titles = onePerLine ? List.of(text.getText().split("\n")) : List.of(parts[0]);
        List<Idea> created = window.getApp().ideas().capture(titles, idea -> {
            idea.setDescription(onePerLine || parts.length < 2 ? "" : parts[1].strip());
            idea.setCategory(category.getValue());
            idea.setPlatform(platform.getValue());
            idea.setPriority(priority.getValue());
            idea.setTags(tags.getValues());
        });
        text.setText("");
        window.toastWithAction(created.size() == 1 ? "Idea saved to the inbox" : created.size() + " ideas saved to the inbox",
                "Open inbox", () -> window.show(com.contentvault.view.Page.INBOX));
        return created;
    }
}
