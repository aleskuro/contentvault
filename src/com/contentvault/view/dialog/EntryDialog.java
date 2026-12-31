package com.contentvault.view.dialog;

import java.time.LocalDate;
import java.time.LocalTime;

import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JTextField;

import com.contentvault.model.CalendarEntry;
import com.contentvault.model.EntryType;
import com.contentvault.model.Idea;
import com.contentvault.model.Platform;
import com.contentvault.util.Validator;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.ParsedField;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.idea.IdeaFields;

/** The form for calendar entries other than an idea's own publication date. */
public class EntryDialog {

    private final MainFrame window;
    private final CalendarEntry entry;
    private final boolean isNew;
    private final FormDialog dialog;

    private final JTextField title = Fields.text("For example: Film the intro");
    private final ChoiceField<EntryType> type = ChoiceField.of(EntryType.class, "Type", false);
    private final ParsedField<LocalDate> date = ParsedField.date();
    private final ParsedField<LocalTime> time = ParsedField.time();
    private final ChoiceField<Platform> platform = ChoiceField.of(Platform.class, "No platform", true);
    private final ChoiceField<Idea> idea;
    private final TextBox notes = new TextBox("Anything to remember", 3);
    private final JCheckBox completed = new JCheckBox("Done");

    private EntryDialog(MainFrame window, CalendarEntry entry, boolean isNew) {
        this.window = window;
        this.entry = entry;
        this.isNew = isNew;
        idea = new ChoiceField<>(() -> window.getApp().getModel().getActiveIdeas(), Idea::getTitle,
                item -> ShapeIcon.status(item.getStatus()), "No idea", true);
        dialog = new FormDialog(window, isNew ? "New calendar entry" : "Calendar entry", 460, "Save", this::save) {
            private static final long serialVersionUID = 1L;

            @Override
            protected JComponent leftButtons() {
                return isNew || !window.canEdit() ? super.leftButtons() : Panels.row(0, Buttons.danger("Delete", null, EntryDialog.this::delete));
            }
        };
        title.setText(entry.getTitle());
        type.setValue(entry.getType());
        date.setValue(entry.getDate());
        time.setValue(entry.getTime());
        platform.setValue(entry.getPlatform());
        idea.setValue(entry.getIdea());
        notes.setText(entry.getNotes());
        completed.setSelected(entry.isCompleted());
        completed.setOpaque(false);
        dialog.getForm()
                .add("title", "Title", title)
                .addPair("type", "Type", type, "platform", "Platform", platform)
                .addPair("date", "Date", date, "time", "Time", time)
                .add("idea", "Belongs to", idea)
                .add("notes", "Notes", notes)
                .addFull(completed);
        if (!window.canEdit()) {
            IdeaFields.setEnabled(false, dialog.getForm());
            dialog.getSubmitButton().setVisible(false);
        }
    }

    public static EntryDialog create(MainFrame window, CalendarEntry draft) {
        return new EntryDialog(window, draft, true);
    }

    public static EntryDialog edit(MainFrame window, CalendarEntry entry) {
        return new EntryDialog(window, entry, false);
    }

    private void save() {
        Validator validator = new Validator();
        validator.required(title.getText(), "title", "Title", 200);
        LocalDate newDate = validator.parse("date", date::getValue);
        LocalTime newTime = validator.parse("time", time::getValue);
        validator.check(newDate != null, "date", "Choose a date");
        validator.throwIfInvalid();
        if (isNew) {
            CalendarEntry created = new CalendarEntry();
            fill(created, newDate, newTime);
            window.getApp().calendar().add(created);
        } else {
            window.getApp().calendar().update(entry, changed -> fill(changed, newDate, newTime));
        }
        window.toast("Saved to the calendar");
    }

    private void fill(CalendarEntry target, LocalDate newDate, LocalTime newTime) {
        target.setTitle(title.getText());
        target.setType(type.getValue());
        target.setDate(newDate);
        target.setTime(newTime);
        target.setPlatform(platform.getValue());
        target.setIdea(idea.getValue());
        target.setNotes(notes.getText());
        target.setCompleted(completed.isSelected());
    }

    private void delete() {
        if (Dialogs.confirm(dialog, "Delete this entry?", "\"" + entry.getTitle() + "\" will be removed from the calendar.", "Delete")
                && window.run(() -> window.getApp().calendar().delete(entry))) {
            dialog.dispose();
        }
    }

    public FormDialog getDialog() { return dialog; }

    public boolean open() {
        return dialog.open();
    }
}
