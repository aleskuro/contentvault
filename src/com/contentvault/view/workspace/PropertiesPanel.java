package com.contentvault.view.workspace;

import java.awt.Dimension;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.function.BiConsumer;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Campaign;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentFormat;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.ParsedField;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.idea.IdeaFields;

/** The column beside an idea with everything that is chosen rather than written. */
public class PropertiesPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int LABEL_WIDTH = 78;

    private final transient IdeaEditor editor;
    private final ChoiceField<IdeaStatus> status = ChoiceField.of(IdeaStatus.class, "Status", false);
    private final ChoiceField<Priority> priority = ChoiceField.of(Priority.class, "Priority", false);
    private final ChoiceField<Category> category;
    private final ChoiceField<Platform> platform = ChoiceField.of(Platform.class, "No platform", true);
    private final ChoiceField<ContentFormat> format = ChoiceField.of(ContentFormat.class, "No format", true);
    private final ParsedField<LocalDate> dueDate = ParsedField.date().named("Due date");
    private final ParsedField<LocalDate> publishDate = ParsedField.date().named("Publication date");
    private final ParsedField<LocalTime> publishTime = ParsedField.time().named("Publication time");
    private final ParsedField<Integer> effort = ParsedField.effort().named("Effort in hours");
    private final MultiField<Tag> tags;
    private final MultiField<ContentPillar> pillars;
    private final MultiField<Topic> topics;
    private final MultiField<ContentCollection> collections;
    private final MultiField<Campaign> campaigns;
    private final JLabel created = Texts.muted("");
    private final JLabel updated = Texts.muted("");

    public PropertiesPanel(IdeaEditor editor) {
        super(new ColumnLayout(4));
        this.editor = editor;
        var app = editor.getApp();
        category = IdeaFields.category(editor.getWindow());
        tags = IdeaFields.tags(editor.getWindow());
        pillars = IdeaFields.pillars(editor.getWindow());
        topics = IdeaFields.topics(editor.getWindow());
        collections = IdeaFields.collections(editor.getWindow());
        campaigns = IdeaFields.campaigns(editor.getWindow());

        status.onChange(value -> editor.getWindow().changeStatus(editor.getIdea(), value));
        choice(priority, Idea::setPriority);
        choice(category, Idea::setCategory);
        choice(platform, Idea::setPlatform);
        choice(format, Idea::setFormat);
        typed(dueDate, Idea::setDueDate);
        typed(publishDate, Idea::setPublishDate);
        typed(publishTime, Idea::setPublishTime);
        typed(effort, Idea::setEffortHours);
        tags.onChange(values -> editor.update(idea -> idea.setTags(values)));
        pillars.onChange(values -> editor.update(idea -> idea.setPillars(values)));
        topics.onChange(values -> editor.update(idea -> idea.setTopics(values)));
        campaigns.onChange(values -> editor.update(idea -> idea.setCampaigns(values)));
        collections.onChange(values -> editor.getWindow().run(() -> app.ideas().setCollections(editor.getIdea(), values)));

        setOpaque(false);
        Panels.pad(this, 16, 16, 28, 16);
        row("Status", status.quiet());
        row("Priority", priority.quiet());
        row("Category", category.quiet());
        row("Platform", platform.quiet());
        row("Format", format.quiet());
        gap();
        row("Due", dueDate);
        row("Publish", publishDate);
        row("Time", publishTime);
        row("Effort", effort);
        gap();
        row("Tags", tags);
        row("Pillars", pillars);
        row("Topics", topics);
        row("Collections", collections);
        row("Campaigns", campaigns);
        gap();
        row("Created", created);
        row("Updated", updated);
        IdeaFields.setEnabled(editor.canEdit(), status, priority, category, platform, format, dueDate, publishDate, publishTime, effort,
                tags, pillars, topics, collections, campaigns);
    }

    private <T> void choice(ChoiceField<T> field, BiConsumer<Idea, T> set) {
        field.onChange(value -> editor.update(idea -> set.accept(idea, value)));
    }

    /** Here a rejected value must reach the field, which shows the reason below itself. */
    private <T> void typed(ParsedField<T> field, BiConsumer<Idea, T> set) {
        field.onChange(value -> editor.getApp().ideas().update(editor.getIdea(), idea -> set.accept(idea, value)));
    }

    private void row(String name, JComponent field) {
        JLabel label = Texts.muted(name);
        label.setLabelFor(field);
        Panels.pad(label, 7, 0, 7, 0);
        label.setPreferredSize(new Dimension(LABEL_WIDTH, label.getPreferredSize().height));
        JPanel row = Panels.with(new RowLayout(2, !(field instanceof JLabel)));
        row.add(label);
        row.add(field instanceof MultiField ? Panels.pad(field, 6, 2, 4, 0) : field, RowLayout.GROW);
        add(row);
    }

    private void gap() {
        add(Panels.pad(Panels.line(new JPanel(null), 1, 0, 0, 0), 0, 0, 0, 0));
    }

    /** Saves a date or number that was typed but not confirmed yet. */
    public void commit() {
        for (ParsedField<?> field : java.util.List.of(dueDate, publishDate, publishTime, effort)) {
            if (field.getField().isFocusOwner()) {
                field.commit();
            }
        }
    }

    public void refresh() {
        Idea idea = editor.getIdea();
        status.setValue(idea.getStatus());
        priority.setValue(idea.getPriority());
        category.setValue(idea.getCategory());
        platform.setValue(idea.getPlatform());
        format.setValue(idea.getFormat());
        dueDate.setValue(idea.getDueDate());
        publishDate.setValue(idea.getPublishDate());
        publishTime.setValue(idea.getPublishTime());
        effort.setValue(idea.getEffortHours());
        tags.setValues(idea.getTags());
        pillars.setValues(idea.getPillars());
        topics.setValues(idea.getTopics());
        campaigns.setValues(idea.getCampaigns());
        collections.setValues(editor.getApp().getModel().getCollectionsOf(idea));
        created.setText(Dates.exact(idea.getCreatedAt()));
        updated.setText(Dates.ago(idea.getUpdatedAt()));
    }
}
