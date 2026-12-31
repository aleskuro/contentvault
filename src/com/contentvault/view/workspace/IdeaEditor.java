package com.contentvault.view.workspace;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.JComponent;
import javax.swing.JPanel;

import com.contentvault.controller.AppContext;
import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Autosave;
import com.contentvault.view.component.ListEditor;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;

/** What the parts of the idea page share: the idea, the automatic saving, and fields that are connected to both. */
public class IdeaEditor {

    private final MainFrame window;
    private final Idea idea;
    private final Autosave autosave;

    public IdeaEditor(MainFrame window, Idea idea, Autosave autosave) {
        this.window = window;
        this.idea = idea;
        this.autosave = autosave;
    }

    public MainFrame getWindow() { return window; }

    public AppContext getApp() { return window.getApp(); }

    public Idea getIdea() { return idea; }

    public Autosave getAutosave() { return autosave; }

    public boolean canEdit() { return window.canEdit(); }

    /** For values that are chosen rather than typed. */
    public void update(Consumer<Idea> edit) {
        window.run(() -> getApp().ideas().update(idea, edit));
    }

    /** For typed text. Returns whether it was saved. */
    public boolean save(Consumer<Idea> edit) {
        return window.run(() -> getApp().ideas().autosave(idea, edit));
    }

    /** A text box that shows one text of the idea and saves it by itself. */
    TextBox textBox(String placeholder, int rows, Function<Idea, String> read, BiConsumer<Idea, String> write) {
        TextBox box = new TextBox(placeholder, rows);
        connect(box, read, write, false);
        return box;
    }

    public void connect(TextBox box, Function<Idea, String> read, BiConsumer<Idea, String> write, boolean required) {
        box.getArea().setEditable(canEdit());
        autosave.bind(box.getArea(), () -> read.apply(idea), text -> save(i -> write.accept(i, text)), required);
    }

    void connect(ListEditor editor, Function<Idea, List<String>> read, BiConsumer<Idea, List<String>> write) {
        autosave.bind(editor, () -> read.apply(idea), lines -> save(i -> write.accept(i, lines)));
    }

    /** A named part of a tab. The hint says what belongs there. */
    static JPanel section(String name, String hint, JComponent content) {
        return section(name, hint, null, content);
    }

    /** @param extra something on the right of the name, such as buttons, or null */
    static JPanel section(String name, String hint, JComponent extra, JComponent content) {
        JPanel heading = Panels.column(2, Texts.strong(name));
        if (hint != null) {
            heading.add(WrappedText.muted(hint));
        }
        return Panels.column(8, extra == null ? heading : Panels.sides(heading, extra), content);
    }
}
