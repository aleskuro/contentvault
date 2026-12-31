package com.contentvault.view.screen;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;

import com.contentvault.model.Category;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.Tag;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Autosave;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.EmptyState;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.idea.IdeaFields;
import com.contentvault.view.idea.IdeaMenu;
import com.contentvault.view.idea.SimilarNotice;
import com.contentvault.view.workspace.IdeaEditor;

/** Goes through new ideas one by one: add the basics, then send each one on. */
public class InboxScreen extends Screen {

    private static final long serialVersionUID = 1L;
    private static final int LIST_WIDTH = 340;
    private static final int LIMIT = 100;

    private final JPanel rows = Panels.pad(Panels.column(0), 8, 8, 16, 8);
    private final JPanel detail = Panels.with(new BorderLayout());
    private transient List<Idea> waiting = List.of();
    private transient Idea selected;
    private transient Detail editor;

    public InboxScreen(MainFrame window) {
        super(window, "Idea Inbox");
        addAction(Buttons.primary("Quick capture", "zap", window::quickCapture));
        JPanel list = Panels.line(Panels.with(new BorderLayout(), Panels.scroll(rows)), 0, 0, 0, 1);
        list.setPreferredSize(new Dimension(LIST_WIDTH, 0));
        JPanel content = Panels.with(new BorderLayout());
        content.add(list, BorderLayout.WEST);
        content.add(detail, BorderLayout.CENTER);
        setContent(content);
        Fields.onKey(content, "DELETE", () -> {
            if (selected != null && canEdit()) {
                window.moveToTrash(List.of(selected));
            }
        });
        Fields.onKey(content, "DOWN", () -> step(1));
        Fields.onKey(content, "UP", () -> step(-1));
    }

    private void step(int direction) {
        int next = placeOfSelected() + direction;
        if (next >= 0 && next < waiting.size()) {
            select(waiting.get(next));
            rows.getComponent(next).requestFocusInWindow();
        }
    }

    /** -1 when nothing is selected or the idea has left the inbox. */
    private int placeOfSelected() {
        return selected == null ? -1 : waiting.indexOf(selected);
    }

    private void select(Idea idea) {
        leave();
        selected = idea;
        refresh();
    }

    @Override
    protected void update() {
        int place = placeOfSelected();
        waiting = app.ideas().findColumn(IdeaStatus.INBOX, new IdeaFilter());
        setNote(waiting.isEmpty() ? "" : waiting.size() + (waiting.size() == 1 ? " idea to sort" : " ideas to sort"));
        if (placeOfSelected() < 0) { // It was moved on, so continue with the one that took its place.
            selected = waiting.isEmpty() ? null : waiting.get(Math.max(0, Math.min(place, waiting.size() - 1)));
        }
        rows.removeAll();
        int shown = Math.min(waiting.size(), Math.max(LIMIT, placeOfSelected() + LIMIT / 2)); // The arrow keys go on beyond the limit.
        for (Idea idea : waiting.subList(0, shown)) {
            VaultRow row = new VaultRow(idea.getTitle(), () -> select(idea));
            Fields.onOwnKey(row, "DOWN", () -> step(1)); // Here the arrows also open the idea beside the list.
            Fields.onOwnKey(row, "UP", () -> step(-1));
            row.setSelected(idea == selected);
            row.setComponentPopupMenu(IdeaMenu.create(window, idea));
            row.add(Texts.body(idea.getTitle()), RowLayout.GROW);
            row.add(Texts.muted(Dates.ago(idea.getCreatedAt())));
            rows.add(row);
        }
        if (shown < waiting.size()) {
            rows.add(Panels.pad(Texts.muted((waiting.size() - shown) + " more. They move up as you sort."), 10, 10, 0, 0));
        }
        showDetail();
        revalidate();
        repaint();
    }

    private void showDetail() {
        if (selected == null) {
            editor = null;
            detail.removeAll();
            detail.add(new EmptyState("inbox", "The inbox is empty", "Every idea has been sorted. New ones from Quick Capture arrive here.",
                    Buttons.secondary("Quick capture", "zap", window::quickCapture)));
        } else {
            if (editor == null || editor.idea != selected) {
                editor = new Detail(selected);
                detail.removeAll();
                detail.add(Panels.scroll(editor.panel));
            }
            editor.refresh();
        }
    }

    @Override
    public void leave() {
        if (editor != null) {
            editor.autosave.flush();
        }
    }

    /** The form for the selected idea. */
    private final class Detail {

        private final Idea idea;
        private final Autosave autosave = new Autosave(() -> { });
        private final JPanel panel = Panels.pad(Panels.column(18), 22, 28, 32, 28);
        private final SimilarNotice similar = new SimilarNotice(window, window::openIdea);
        private final ChoiceField<Priority> priority = ChoiceField.of(Priority.class, "Priority", false);
        private final ChoiceField<Category> category = IdeaFields.category(window);
        private final ChoiceField<Platform> platform = ChoiceField.of(Platform.class, "No platform", true);
        private final MultiField<Tag> tags = IdeaFields.tags(window).framed();

        Detail(Idea idea) {
            this.idea = idea;
            IdeaEditor edit = new IdeaEditor(window, idea, autosave);
            TextBox title = TextBox.title(19);
            edit.connect(title, Idea::getTitle, Idea::setTitle, true);
            TextBox description = new TextBox("Add a sentence or two while you still remember what you meant", 5);
            edit.connect(description, Idea::getDescription, Idea::setDescription, false);
            priority.onChange(value -> edit.update(i -> i.setPriority(value)));
            category.onChange(value -> edit.update(i -> i.setCategory(value)));
            platform.onChange(value -> edit.update(i -> i.setPlatform(value)));
            tags.onChange(values -> edit.update(i -> i.setTags(values)));

            Form form = new Form()
                    .add("description", "Description", description)
                    .addPair("priority", "Priority", priority, "category", "Category", category)
                    .addPair("platform", "Platform", platform, "tags", "Tags", tags);
            JPanel moves = Panels.wrap(8,
                    move("Keep for later", IdeaStatus.BACKLOG, true), move("Start researching", IdeaStatus.RESEARCHING, false),
                    move("Start developing", IdeaStatus.DEVELOPING, false));
            JButton archive = Buttons.quiet("Archive", "archive", () -> {
                autosave.flush();
                IdeaMenu.archive(window, List.of(idea));
            });
            JButton trash = Buttons.quiet("Trash", "trash-2", () -> window.moveToTrash(List.of(idea)));
            JPanel others = Panels.wrap(4, Buttons.quiet("Open full page", "external-link", () -> window.openIdea(idea)), archive, trash);
            panel.add(title);
            panel.add(similar);
            panel.add(form);
            panel.add(moves);
            panel.add(others);
            IdeaFields.setEnabled(canEdit(), priority, category, platform, tags, moves, archive, trash);
        }

        private JButton move(String text, IdeaStatus status, boolean main) {
            Runnable action = () -> {
                autosave.flush();
                window.changeStatus(idea, status);
            };
            return main ? Buttons.primary(text, null, action) : Buttons.secondary(text, null, action);
        }

        void refresh() {
            autosave.refresh();
            similar.check(idea.getTitle(), idea);
            priority.setValue(idea.getPriority());
            category.setValue(idea.getCategory());
            platform.setValue(idea.getPlatform());
            tags.setValues(idea.getTags());
        }
    }
}
