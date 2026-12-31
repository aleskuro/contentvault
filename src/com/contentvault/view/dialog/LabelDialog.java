package com.contentvault.view.dialog;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JTextField;

import com.contentvault.model.Campaign;
import com.contentvault.model.CampaignStatus;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.Label;
import com.contentvault.model.LabelColor;
import com.contentvault.model.Topic;
import com.contentvault.util.Validator;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Form;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.ParsedField;
import com.contentvault.view.component.SwatchField;
import com.contentvault.view.component.TextBox;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** Creates and edits every kind of label: categories, tags, pillars, topics, collections and campaigns. */
public class LabelDialog<T extends Label> {

    private static final List<String> ICONS = List.of("folder", "lightbulb", "graduation-cap", "star", "heart", "trophy", "target", "rocket",
            "megaphone", "message-circle", "video", "camera", "mic", "music", "image", "palette", "pen-line", "book-open", "newspaper",
            "briefcase", "shopping-bag", "trending-up", "users", "coffee", "leaf", "wrench", "code", "globe", "sparkles", "layers", "bookmark", "flag");

    private final MainFrame window;
    private final T label;
    private final FormDialog dialog;
    private final JTextField name = Fields.text("");
    private final TextBox description = new TextBox("Optional", 2);
    private final SwatchField<LabelColor> color = new SwatchField<>(List.of(LabelColor.values()),
            option -> SwatchField.circle(Theme.color(option)), LabelColor::getLabel);
    private final SwatchField<String> icon = new SwatchField<>(ICONS, option -> Icons.get(option), option -> option.replace('-', ' '));
    private final TextBox goal = new TextBox("What should be different when it ends?", 2);
    private final ChoiceField<CampaignStatus> status = ChoiceField.of(CampaignStatus.class, "Status", false);
    private final ParsedField<LocalDate> startDate = ParsedField.date();
    private final ParsedField<LocalDate> endDate = ParsedField.date();
    private final ChoiceField<Topic> parent;

    /** @param label a saved label to edit, or a new one without an ID */
    public LabelDialog(MainFrame window, T label) {
        this.window = window;
        this.label = label;
        String kind = label.getKindName().toLowerCase();
        parent = ChoiceField.of(() -> window.getApp().getModel().getTopics().stream()
                .filter(topic -> !topic.isSubtopic() && topic != label).toList(), "None, this is a main topic");
        boolean isNew = label.getId() == 0;
        dialog = new FormDialog(window, (isNew ? "New " : "Edit ") + kind, 460, isNew ? "Create " + kind : "Save", this::save);

        name.setText(label.getName());
        description.setText(label.getDescription());
        color.setValue(label.getColor());
        Form form = dialog.getForm().add("name", "Name", name);
        if (label instanceof Topic topic) {
            parent.setValue(topic.getParent());
            form.add("parent", "Belongs to", parent);
        }
        form.add("description", "Description", description);
        if (label instanceof Campaign campaign) {
            goal.setText(campaign.getGoal());
            status.setValue(campaign.getStatus());
            startDate.setValue(campaign.getStartDate());
            endDate.setValue(campaign.getEndDate());
            form.add("goal", "Goal", goal)
                    .add("status", "Status", status)
                    .addPair("startDate", "Start", startDate, "endDate", "End", endDate);
        }
        form.add("color", "Colour", color);
        if (label instanceof Category || label instanceof ContentCollection) {
            icon.setValue(label instanceof Category category ? category.getIcon() : ((ContentCollection) label).getIcon());
            form.add("icon", "Icon", icon);
        }
    }

    private void save() {
        Validator validator = new Validator();
        LocalDate start = validator.parse("startDate", startDate::getValue);
        LocalDate end = validator.parse("endDate", endDate::getValue);
        validator.throwIfInvalid();
        Consumer<T> edit = target -> fill(target, start, end);
        if (label.getId() == 0) {
            edit.accept(label);
            window.getApp().organization().add(label);
        } else {
            window.getApp().organization().update(label, edit);
        }
    }

    private void fill(T target, LocalDate start, LocalDate end) {
        target.setName(name.getText().trim());
        target.setDescription(description.getText().trim());
        target.setColor(color.getValue());
        if (target instanceof Topic topic) {
            topic.setParent(parent.getValue());
        } else if (target instanceof Category category) {
            category.setIcon(icon.getValue());
        } else if (target instanceof ContentCollection collection) {
            collection.setIcon(icon.getValue());
        } else if (target instanceof Campaign campaign) {
            campaign.setGoal(goal.getText().trim());
            campaign.setStatus(status.getValue());
            campaign.setStartDate(start);
            campaign.setEndDate(end);
        }
    }

    public FormDialog getDialog() { return dialog; }

    public boolean open() {
        return dialog.open();
    }

    /** Asks, then deletes a label. The ideas that used it stay. */
    public static boolean delete(MainFrame window, Label label) {
        String kind = label.getKindName().toLowerCase();
        return Dialogs.confirm(window, "Delete this " + kind + "?",
                "\"" + label.getName() + "\" will be removed everywhere. The ideas and files in it stay. This cannot be undone.", "Delete " + kind)
                && window.run(() -> window.getApp().organization().delete(label));
    }
}
