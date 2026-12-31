package com.contentvault.controller;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import com.contentvault.model.Campaign;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaTemplate;
import com.contentvault.model.ItemKind;
import com.contentvault.model.Label;
import com.contentvault.model.Resource;
import com.contentvault.model.Tag;
import com.contentvault.model.Topic;
import com.contentvault.model.VaultItem;
import com.contentvault.util.ValidationException;
import com.contentvault.util.Validator;

/** Manages categories, tags, content pillars, topics, collections and campaigns. */
public class OrganizationController extends Controller {

    OrganizationController(AppContext app) {
        super(app);
    }

    /** Adds a label. Two labels of the same kind cannot share a name. */
    public <T extends Label> T add(T label) {
        requireEditor();
        check(label);
        if (label instanceof Category category) {
            category.setPosition(model().getCategories().size());
        }
        inTransaction(() -> {
            app.getLabelDao().insert(label, workspaceId());
            if (label instanceof ContentCollection || label instanceof Campaign) {
                log(label, "created", "");
            }
        });
        listOf(label).add(label);
        sort(label);
        model().fireChanged();
        return label;
    }

    /** Changes a label. If the new values are not valid, the old ones are put back. */
    public <T extends Label> void update(T label, Consumer<T> edit) {
        requireEditor();
        Label before = label.copy();
        try {
            edit.accept(label);
            check(label);
            label.touch();
            app.getLabelDao().update(label);
        } catch (RuntimeException problem) {
            label.copyStateFrom(before);
            throw problem;
        }
        sort(label);
        model().fireChanged();
    }

    private void check(Label label) {
        Validator validator = new Validator();
        String name = label instanceof Tag ? label.getName().replaceFirst("^#+", "") : label.getName();
        label.setName(validator.required(name, "name", "Name", 60));
        for (Label other : listOf(label)) {
            boolean sameLevel = !(label instanceof Topic topic) || ((Topic) other).getParent() == topic.getParent();
            validator.check(other == label || !sameLevel || !other.getName().equalsIgnoreCase(label.getName()), "name",
                    "A " + label.getKindName() + " named \"" + label.getName() + "\" already exists");
        }
        if (label instanceof Topic topic && topic.isSubtopic()) {
            validator.check(!topic.getParent().isSubtopic(), "name", "A subtopic cannot have its own subtopics");
        }
        if (label instanceof Campaign campaign) {
            validator.dateOrder(campaign.getStartDate(), campaign.getEndDate(), "endDate");
        }
        validator.throwIfInvalid();
    }

    /** Deletes a label. The ideas, resources and research that used it are kept. */
    public void delete(Label label) {
        requireEditor();
        inTransaction(() -> {
            app.getLabelDao().delete(label); // The database removes the links by itself.
            if (label instanceof ContentCollection || label instanceof Campaign) {
                log(label, "deleted", "");
            }
        });
        listOf(label).remove(label);
        if (label instanceof Topic) {
            model().getTopics().removeIf(topic -> topic.getParent() == label);
        }
        for (VaultItem item : model().getAllItems()) {
            item.getTags().remove(label);
            if (item instanceof Idea idea) {
                idea.getPillars().remove(label);
                idea.getCampaigns().remove(label);
                idea.getTopics().removeIf(topic -> topic == label || topic.getParent() == label);
                if (idea.getCategory() == label) {
                    idea.setCategory(null);
                }
            }
        }
        for (IdeaTemplate template : model().getTemplates()) {
            if (template.getContent().getCategory() == label) {
                template.getContent().setCategory(null);
            }
        }
        // Older snapshots may still point at the deleted label, so they can no longer be restored.
        model().getUndoStack().clear();
        model().fireChanged();
    }

    @SuppressWarnings("unchecked")
    private List<Label> listOf(Label label) {
        List<? extends Label> list;
        if (label instanceof Category) {
            list = model().getCategories();
        } else if (label instanceof Tag) {
            list = model().getTags();
        } else if (label instanceof ContentPillar) {
            list = model().getPillars();
        } else if (label instanceof Topic) {
            list = model().getTopics();
        } else if (label instanceof ContentCollection) {
            list = model().getCollections();
        } else {
            list = model().getCampaigns();
        }
        return (List<Label>) list;
    }

    /** Categories keep the order people gave them. Everything else is alphabetical. */
    private void sort(Label label) {
        if (!(label instanceof Category)) {
            listOf(label).sort(Comparator.comparing(Label::getName, String.CASE_INSENSITIVE_ORDER));
        }
    }

    /** Moves a category up (-1) or down (+1) in the list. */
    public void moveCategory(Category category, int step) {
        requireEditor();
        List<Category> categories = model().getCategories();
        int target = categories.indexOf(category) + step;
        if (target < 0 || target >= categories.size()) {
            return;
        }
        categories.remove(category);
        categories.add(target, category);
        inTransaction(() -> {
            for (int i = 0; i < categories.size(); i++) {
                categories.get(i).setPosition(i);
                app.getLabelDao().update(categories.get(i));
            }
        });
        model().fireChanged();
    }

    // Collections and campaigns

    public void addToCollection(ContentCollection collection, List<? extends VaultItem> items) {
        requireEditor();
        List<String> added = new ArrayList<>();
        for (VaultItem item : items) {
            boolean isNew = item instanceof Idea idea
                    ? !collection.getIdeas().contains(idea) && collection.getIdeas().add(idea)
                    : item instanceof Resource resource && !collection.getResources().contains(resource) && collection.getResources().add(resource);
            if (isNew) {
                added.add("Added \"" + item.getTitle() + "\"");
            }
        }
        saveItems(collection, added);
    }

    public void removeFromCollection(ContentCollection collection, List<? extends VaultItem> items) {
        requireEditor();
        List<String> removed = new ArrayList<>();
        for (VaultItem item : items) {
            if (collection.getIdeas().remove(item) || collection.getResources().remove(item)) {
                removed.add("Removed \"" + item.getTitle() + "\"");
            }
        }
        saveItems(collection, removed);
    }

    private void saveItems(ContentCollection collection, List<String> changes) {
        if (changes.isEmpty()) {
            return;
        }
        collection.touch();
        inTransaction(() -> {
            app.getLabelDao().update(collection);
            app.getLabelDao().saveCollectionItems(collection);
            log(collection, "updated", String.join("\n", changes));
        });
        model().fireChanged();
    }

    /** Moves an item one place up (-1) or down (+1) among the items people can see. */
    public void moveInCollection(ContentCollection collection, VaultItem item, int step) {
        requireEditor();
        if (item instanceof Idea idea) {
            moveItem(collection.getIdeas(), idea, step);
        } else if (item instanceof Resource resource) {
            moveItem(collection.getResources(), resource, step);
        }
        inTransaction(() -> app.getLabelDao().saveCollectionItems(collection));
        model().fireChanged();
    }

    private static <T extends VaultItem> void moveItem(List<T> items, T item, int step) {
        int target = items.indexOf(item) + step;
        while (target >= 0 && target < items.size() && items.get(target).isTrashed()) {
            target += step; // Skip hidden items, or the move would seem to do nothing.
        }
        if (target >= 0 && target < items.size()) {
            items.remove(item);
            items.add(target, item);
        }
    }

    public void addToCampaign(Campaign campaign, List<Idea> ideas) {
        change(ideas, idea -> {
            if (!idea.getCampaigns().contains(campaign)) {
                idea.getCampaigns().add(campaign);
            }
        }, null, "Added " + count(ideas.size(), ItemKind.IDEA) + " to " + campaign.getName());
    }

    public void removeFromCampaign(Campaign campaign, List<Idea> ideas) {
        change(ideas, idea -> idea.getCampaigns().remove(campaign), null,
                "Removed " + count(ideas.size(), ItemKind.IDEA) + " from " + campaign.getName());
    }

    /** Finds a topic by name or adds it. Subtopics need the topic they belong to. */
    public Topic findOrAddTopic(String name, Topic parent) {
        for (Topic topic : model().getTopics()) {
            if (topic.getParent() == parent && topic.getName().equalsIgnoreCase(name.trim())) {
                return topic;
            }
        }
        if (parent != null && parent.isSubtopic()) {
            throw new ValidationException("name", "A subtopic cannot have its own subtopics");
        }
        Topic topic = new Topic();
        topic.setName(name);
        topic.setParent(parent);
        return add(topic);
    }
}
