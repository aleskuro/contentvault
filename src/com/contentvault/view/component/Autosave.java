package com.contentvault.view.component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.text.JTextComponent;

/**
 * Saves text fields by themselves: shortly after typing stops, when the field
 * loses the focus, and when the screen closes. It never changes a text while
 * someone is still working on it.
 */
public class Autosave {

    private static final int PAUSE_MILLISECONDS = 700;

    private final List<Binding> bindings = new ArrayList<>();
    private final Runnable whenSaved;

    /** @param whenSaved runs after every save, for example to show "Saved" */
    public Autosave(Runnable whenSaved) {
        this.whenSaved = whenSaved;
    }

    /**
     * Connects a field to a saved text.
     *
     * @param save     stores the text and returns whether that worked
     * @param required an empty text is not saved and the old one comes back
     */
    public void bind(JTextComponent field, Supplier<String> read, Predicate<String> save, boolean required) {
        connect(field, new TextBinding(field, read, save, required, true));
    }

    /**
     * For text that is only right once it is complete, such as a web address.
     * It is saved when someone leaves the field or presses Enter.
     */
    public void bindWhenDone(JTextField field, Supplier<String> read, Predicate<String> save, boolean required) {
        TextBinding binding = new TextBinding(field, read, save, required, false);
        connect(field, binding);
        field.addActionListener(event -> binding.finish(false));
    }

    private void connect(JTextComponent field, TextBinding binding) {
        Fields.onType(field, binding::typed);
        Fields.onFocusLost(field, () -> binding.finish(false));
        bindings.add(binding);
    }

    public void bind(ListEditor editor, Supplier<List<String>> read, Predicate<List<String>> save) {
        Binding binding = new Binding(true) {
            @Override
            void show() { editor.setValues(read.get()); }

            @Override
            boolean store() { return save.test(editor.getValues()); }

            @Override
            boolean isComplete() { return true; }

            @Override
            boolean differsOnlyInSpaces() { return editor.getValues().equals(read.get()); }
        };
        editor.onType(binding::typed);
        bindings.add(binding);
    }

    /** Shows the saved texts, except in fields someone is working on. */
    public void refresh() {
        for (Binding binding : bindings) {
            binding.refresh();
        }
    }

    /** Saves everything that is waiting, because the screen closes or something is about to use the texts. */
    public void flush() {
        for (Binding binding : bindings) {
            binding.finish(true);
        }
    }

    /** One field and the text it belongs to. */
    private abstract class Binding {

        private final Timer timer = new Timer(PAUSE_MILLISECONDS, event -> pause());
        private final boolean savesWhileTyping;
        private boolean unsaved;
        /** True from the first key until the person leaves the field. */
        private boolean typing;
        /** True while this class changes the field itself, which is not typing. */
        private boolean showing;

        Binding(boolean savesWhileTyping) {
            this.savesWhileTyping = savesWhileTyping;
            timer.setRepeats(false);
        }

        abstract void show();

        abstract boolean store();

        /** Whether the text may be saved at all. */
        abstract boolean isComplete();

        /** Saving removes spaces at the ends. That must not happen in front of someone who is about to type the next word. */
        abstract boolean differsOnlyInSpaces();

        void typed() {
            if (!showing) {
                unsaved = true;
                typing = true;
                if (savesWhileTyping) {
                    timer.restart();
                }
            }
        }

        private void pause() {
            if (unsaved && isComplete() && store()) {
                unsaved = false;
                whenSaved.run();
            }
        }

        void refresh() {
            if (!unsaved && !(typing && differsOnlyInSpaces())) {
                showSaved();
            }
        }

        /** @param closing there is no later chance, so text that cannot be saved gives way to the saved one */
        void finish(boolean closing) {
            timer.stop();
            if (!typing) {
                return;
            }
            boolean waiting = unsaved;
            boolean saved = waiting && isComplete() && store();
            if (saved) {
                whenSaved.run();
            }
            // A mistake stays in the field, so it can be corrected.
            boolean mistake = waiting && !saved && isComplete() && !closing;
            unsaved = mistake;
            typing = mistake;
            mark(mistake);
            if (!mistake) {
                showSaved();
            }
        }

        void mark(boolean mistake) { }

        private void showSaved() {
            showing = true;
            show();
            showing = false;
        }
    }

    private final class TextBinding extends Binding {

        private final JTextComponent field;
        private final Supplier<String> read;
        private final Predicate<String> save;
        private final boolean required;

        TextBinding(JTextComponent field, Supplier<String> read, Predicate<String> save, boolean required, boolean savesWhileTyping) {
            super(savesWhileTyping);
            this.field = field;
            this.read = read;
            this.save = save;
            this.required = required;
        }

        @Override
        void show() {
            if (!field.getText().equals(read.get())) {
                TextUndo.replaceText(field, read.get());
            }
        }

        @Override
        boolean store() { return save.test(field.getText()); }

        @Override
        boolean isComplete() { return !(required && field.getText().isBlank()); }

        @Override
        boolean differsOnlyInSpaces() { return field.getText().strip().equals(read.get().strip()); }

        @Override
        void mark(boolean mistake) { Fields.showError(field, mistake ? "Not saved yet" : null); }
    }
}
