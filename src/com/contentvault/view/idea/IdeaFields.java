package com.contentvault.view.idea;

import java.awt.Component;
import java.awt.Container;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.JComponent;

import com.contentvault.controller.AppContext;
import com.contentvault.model.Campaign;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Label;
import com.contentvault.model.LabelColor;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ListEditor;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.ShapeIcon;

/** Fields for choosing labels. New labels can be created without leaving the field. */
public final class IdeaFields {

    private IdeaFields() {
    }

    public static ChoiceField<Category> category(MainFrame window) {
        return ChoiceField.of(window.getApp().getModel()::getCategories, "No category").withCreator(creator(window, Category::new));
    }

    public static MultiField<Tag> tags(MainFrame window) {
        return MultiField.of(window.getApp().getModel()::getTags, "Add tags").withCreator(creator(window, Tag::new));
    }

    public static MultiField<ContentPillar> pillars(MainFrame window) {
        return MultiField.of(window.getApp().getModel()::getPillars, "Add pillars").withCreator(creator(window, ContentPillar::new));
    }

    public static MultiField<ContentCollection> collections(MainFrame window) {
        return MultiField.of(window.getApp().getModel()::getCollections, "Add to collection").withCreator(creator(window, ContentCollection::new));
    }

    public static MultiField<Campaign> campaigns(MainFrame window) {
        return MultiField.of(window.getApp().getModel()::getCampaigns, "Add to campaign").withCreator(creator(window, Campaign::new));
    }

    /** Topics and subtopics in one list. A new name written as "Topic / Subtopic" creates both. */
    public static MultiField<Topic> topics(MainFrame window) {
        return new MultiField<>(() -> window.getApp().getModel().getTopics(), IdeaFields::fullName, ShapeIcon::dot, "Add topics")
                .withCreator(name -> create(window, () -> {
                    String[] parts = name.split("/", 2);
                    Topic topic = window.getApp().organization().findOrAddTopic(parts[0].trim(), null);
                    return parts.length == 1 || parts[1].isBlank() ? topic
                            : window.getApp().organization().findOrAddTopic(parts[1].trim(), topic);
                }));
    }

    public static String fullName(Topic topic) {
        return topic.isSubtopic() ? topic.getParent().getName() + " / " + topic.getName() : topic.getName();
    }

    /** Turns a name that was typed in a list into a new label. */
    static <L extends Label> Function<String, L> creator(MainFrame window, Supplier<L> blank) {
        return name -> create(window, () -> named(window.getApp(), blank.get(), name));
    }

    /** Returns null when it did not work. The window has shown the reason by then. */
    private static <T> T create(MainFrame window, Supplier<T> action) {
        Object[] created = new Object[1];
        window.run(() -> created[0] = action.get());
        @SuppressWarnings("unchecked")
        T result = (T) created[0];
        return result;
    }

    /** Gives every new label a colour, so they are easy to tell apart from the start. */
    private static <T extends Label> T named(AppContext app, T label, String name) {
        label.setName(name);
        LabelColor[] colors = LabelColor.values();
        label.setColor(colors[1 + Math.floorMod(name.toLowerCase().hashCode(), colors.length - 1)]);
        return app.organization().add(label);
    }

    /** Turns a set of fields on or off, for people who may only read. */
    public static void setEnabled(boolean enabled, JComponent... fields) {
        for (JComponent field : fields) {
            enable(field, enabled);
        }
    }

    private static void enable(Component component, boolean enabled) {
        component.setEnabled(enabled);
        boolean handlesItself = component instanceof MultiField || component instanceof ListEditor;
        if (!handlesItself && component instanceof Container container) {
            for (Component child : container.getComponents()) {
                enable(child, enabled);
            }
        }
    }
}
