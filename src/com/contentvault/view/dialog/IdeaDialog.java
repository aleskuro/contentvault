package com.contentvault.view.dialog;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JTextField;
import javax.swing.Timer;

import com.contentvault.model.Category;
import com.contentvault.model.ContentFormat;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.IdeaTemplate;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.Tag;
import com.contentvault.structure.Change;
import com.contentvault.util.Validator;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.ParsedField;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.idea.IdeaFields;
import com.contentvault.view.idea.SimilarNotice;

/** The form for a new idea, and for quick changes to an existing one. Only the title is required. */
public class IdeaDialog {

    private final MainFrame window;
    private final FormDialog dialog;
    /** Holds the values that have no field here, for example from a template. */
    private Idea draft;

    private final JTextField title = Fields.text("What is it about?");
    private final TextBox description = new TextBox("Add a short description", 3);
    private final ChoiceField<IdeaStatus> status = ChoiceField.of(IdeaStatus.class, "Status", false);
    private final ChoiceField<Priority> priority = ChoiceField.of(Priority.class, "Priority", false);
    private final ChoiceField<Category> category;
    private final ChoiceField<Platform> platform = ChoiceField.of(Platform.class, "No platform", true);
    private final ChoiceField<ContentFormat> format = ChoiceField.of(ContentFormat.class, "No format", true);
    private final ParsedField<LocalDate> dueDate = ParsedField.date();
    private final ParsedField<LocalDate> publishDate = ParsedField.date();
    private final ParsedField<LocalTime> publishTime = ParsedField.time();
    private final ParsedField<Integer> effort = ParsedField.effort();
    private final MultiField<Tag> tags;

    /** The idea to change, or null when a new one is created. */
    private final Idea existing;

    public IdeaDialog(MainFrame window, Idea draft) {
        this(window, draft, null);
    }

    public static IdeaDialog edit(MainFrame window, Idea idea) {
        return new IdeaDialog(window, new Idea(idea), idea);
    }

    private IdeaDialog(MainFrame window, Idea draft, Idea existing) {
        this.window = window;
        this.draft = draft;
        this.existing = existing;
        category = IdeaFields.category(window);
        tags = IdeaFields.tags(window).framed();
        dialog = new FormDialog(window, existing == null ? "New idea" : "Edit " + existing.getKey(), 560,
                existing == null ? "Create idea" : "Save changes", this::save);

        List<IdeaTemplate> templates = window.getApp().getModel().getTemplates();
        if (existing == null && !templates.isEmpty()) {
            ChoiceField<IdeaTemplate> template = new ChoiceField<>(() -> templates, IdeaTemplate::getName, item -> null,
                    "No template", true);
            template.onChange(this::useTemplate);
            dialog.getForm().add("template", "Start from a template", template);
        }
        SimilarNotice similar = new SimilarNotice(window, idea -> {
            dialog.dispose();
            window.openIdea(idea);
        });
        Timer check = new Timer(300, event -> similar.check(title.getText(), existing));
        check.setRepeats(false);
        Fields.onType(title, check::restart);

        dialog.getForm()
                .add("title", "Title", title)
                .addFull(similar)
                .add("description", "Description", description)
                .addPair("status", "Status", status, "priority", "Priority", priority)
                .addPair("category", "Category", category, "platform", "Platform", platform)
                .addPair("format", "Format", format, "effort", "Effort in hours", effort)
                .addPair("dueDate", "Due date", dueDate, "tags", "Tags", tags)
                .addPair("publishDate", "Publication date", publishDate, "publishTime", "Publication time", publishTime);
        showDraft();
        dueDate.setValue(draft.getDueDate());
        publishDate.setValue(draft.getPublishDate());
        publishTime.setValue(draft.getPublishTime());
    }

    private void showDraft() {
        title.setText(draft.getTitle());
        description.setText(draft.getDescription());
        status.setValue(draft.getStatus());
        priority.setValue(draft.getPriority());
        category.setValue(draft.getCategory());
        platform.setValue(draft.getPlatform());
        format.setValue(draft.getFormat());
        effort.setValue(draft.getEffortHours());
        tags.setValues(draft.getTags());
    }

    /** Takes over the template's values. The title and the dates stay as typed, because templates have none. */
    private void useTemplate(IdeaTemplate template) {
        String typedTitle = title.getText();
        draft = template == null ? new Idea() : window.getApp().ideas().draftFrom(template);
        showDraft();
        title.setText(typedTitle);
    }

    private void save() {
        Validator validator = new Validator();
        String newTitle = validator.required(title.getText(), "title", "Title", 300);
        Integer hours = validator.parse("effort", effort::getValue);
        LocalDate due = validator.parse("dueDate", dueDate::getValue);
        LocalDate publish = validator.parse("publishDate", publishDate::getValue);
        LocalTime time = validator.parse("publishTime", publishTime::getValue);
        validator.throwIfInvalid();
        Consumer<Idea> fill = idea -> {
            idea.setTitle(newTitle);
            idea.setDescription(description.getText().trim());
            idea.setPriority(priority.getValue());
            idea.setCategory(category.getValue());
            idea.setPlatform(platform.getValue());
            idea.setFormat(format.getValue());
            idea.setEffortHours(hours);
            idea.setDueDate(due);
            idea.setPublishDate(publish);
            idea.setPublishTime(time);
            idea.setTags(tags.getValues());
            if (idea.getStatus() != status.getValue()) {
                idea.changeStatus(status.getValue()); // Also sets the dates that belong to the status.
            }
        };
        if (existing != null) {
            Change before = window.latestChange();
            window.getApp().ideas().update(existing, fill);
            window.toastWithUndo(existing.getKey() + " saved", before);
            return;
        }
        Idea idea = new Idea(draft);
        idea.setStatus(IdeaStatus.INBOX);
        fill.accept(idea);
        Idea created = window.getApp().ideas().create(idea);
        window.toastWithAction(created.getKey() + " created", "Open", () -> window.openIdea(created));
    }

    public FormDialog getDialog() { return dialog; }

    public boolean open() {
        return dialog.open();
    }
}
