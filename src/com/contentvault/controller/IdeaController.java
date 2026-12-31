package com.contentvault.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.algorithm.TitleSimilarity;
import com.contentvault.model.ActivityLog;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentDraft;
import com.contentvault.model.DraftField;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaLink;
import com.contentvault.model.IdeaSort;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.IdeaTemplate;
import com.contentvault.model.ItemKind;
import com.contentvault.model.SavedView;
import com.contentvault.structure.Change;
import com.contentvault.util.ValidationException;
import com.contentvault.util.Validator;

/** Creates, changes, finds and organizes content ideas. */
public class IdeaController extends Controller {

    /** Below this gap two neighbouring cards are too close to fit another between them. */
    private static final double SMALLEST_GAP = 1e-6;

    IdeaController(AppContext app) {
        super(app);
    }

    /** An existing idea with a title close to one being typed. */
    public record SimilarIdea(Idea idea, double score) {
    }

    // Finding

    /** Filters with linear search, then orders with merge sort. */
    public List<Idea> find(IdeaFilter filter, IdeaSort sort, boolean ascending) {
        List<Idea> found = LinearSearch.findAll(model().getIdeas(), filter::matches);
        return MergeSort.sort(found, sort.comparator(ascending));
    }

    /** One board column with the filters applied. */
    public List<Idea> findColumn(IdeaStatus status, IdeaFilter filter) {
        return LinearSearch.findAll(model().getColumn(status), filter::matchesExceptStatus);
    }

    public List<SimilarIdea> findSimilar(String title, Idea except) {
        TitleSimilarity.Fingerprint wanted = TitleSimilarity.fingerprint(title);
        List<SimilarIdea> similar = new ArrayList<>();
        for (Idea idea : model().getExistingIdeas()) {
            double score = idea == except ? 0 : TitleSimilarity.score(wanted, TitleSimilarity.fingerprint(idea.getTitle()));
            if (score >= TitleSimilarity.LIKELY_DUPLICATE) {
                similar.add(new SimilarIdea(idea, score));
            }
        }
        List<SimilarIdea> best = MergeSort.sort(similar, Comparator.comparingDouble(SimilarIdea::score).reversed());
        return best.subList(0, Math.min(5, best.size()));
    }

    /** Groups of active ideas that look like duplicates of each other. */
    public List<List<Idea>> findDuplicates() {
        List<Idea> active = model().getActiveIdeas();
        List<List<Idea>> groups = new ArrayList<>();
        for (List<Integer> positions : TitleSimilarity.findGroups(active.stream().map(Idea::getTitle).toList())) {
            groups.add(positions.stream().map(active::get).toList());
        }
        return groups;
    }

    // Creating

    /** Saves a new idea. Only the title is required. */
    public Idea create(Idea draft) {
        return insert(List.of(draft), "created", "").get(0);
    }

    /** Saves one inbox idea per title. The first title ends up on top. */
    public List<Idea> capture(List<String> titles) {
        return capture(titles, idea -> { });
    }

    /** @param details fills in what all of these ideas have in common */
    public List<Idea> capture(List<String> titles, Consumer<Idea> details) {
        List<Idea> drafts = new ArrayList<>();
        for (String title : titles) {
            if (!title.isBlank()) {
                Idea draft = new Idea(title.trim());
                details.accept(draft);
                drafts.add(draft);
            }
        }
        if (drafts.isEmpty()) {
            throw new ValidationException("title", "Write an idea first");
        }
        Collections.reverse(drafts); // Each new idea goes on top, so the first title is saved last.
        List<Idea> created = insert(drafts, "captured", "");
        Collections.reverse(created);
        return created;
    }

    private List<Idea> insert(List<Idea> drafts, String action, String details) {
        requireEditor();
        List<Idea> created = new ArrayList<>();
        for (Idea draft : drafts) {
            Idea idea = new Idea(draft);
            idea.setCreatedAt(LocalDateTime.now());
            idea.setUpdatedAt(idea.getCreatedAt());
            idea.setPosition(topOfColumn(idea.getStatus(), idea) - created.size());
            validate(idea);
            created.add(idea);
        }
        inTransaction(() -> {
            for (Idea idea : created) {
                idea.setNumber(app.getIdeaDao().nextNumber(workspaceId()));
                app.getIdeaDao().insert(idea, workspaceId(), userId());
                log(idea, action, details);
            }
        });
        for (Idea idea : created) {
            model().getIdeas().add(idea);
            model().getRecentlyAdded().add(idea);
        }
        model().fireChanged();
        return created;
    }

    /** Copies ideas with everything except their dates. */
    public List<Idea> duplicate(List<Idea> originals) {
        List<Idea> copies = new ArrayList<>();
        for (Idea original : originals) {
            Idea copy = new Idea(original);
            String title = original.getTitle();
            copy.setTitle((title.length() > 290 ? title.substring(0, 290) : title) + " (copy)");
            if (!original.getStatus().isOpen()) {
                copy.setStatus(IdeaStatus.BACKLOG); // A copy is new work, so it is not published yet.
            }
            copy.setPreviousStatus(null);
            copy.setPublishedAt(null);
            copy.setDueDate(null);
            copy.setPublishDate(null);
            copies.add(insert(List.of(copy), "duplicated", "Copied from " + original.getKey() + " " + title).get(0));
        }
        return copies;
    }

    // Changing

    /** Changes one property. Can be undone. */
    public void update(Idea idea, Consumer<Idea> edit) {
        change(List.of(idea), edit, null, "Changed " + idea.getKey());
    }

    /** Saves text while someone types. */
    public void autosave(Idea idea, Consumer<Idea> edit) {
        changeText(idea, edit);
    }

    /** Applies the same change to many ideas as one step. */
    public void updateAll(List<Idea> ideas, Consumer<Idea> edit) {
        change(ideas, edit, null, "Changed " + count(ideas.size(), ItemKind.IDEA));
    }

    /**
     * Moves a card on the board.
     *
     * @param above the card that should end up directly above it, or null for the top
     */
    public void move(Idea idea, IdeaStatus status, Idea above) {
        requireEditor();
        if (above == idea || isAlreadyBelow(above, status, idea)) {
            return;
        }
        double position = positionBelow(above, status, idea);
        if (idea.getStatus() != status) {
            change(List.of(idea), moved -> {
                moved.changeStatus(status);
                moved.setPosition(position);
            }, null, "Moved " + idea.getKey() + " to " + status.getLabel());
            return;
        }
        // Reordering inside a column is not an edit, so the update date and history stay as they are.
        double previous = idea.getPosition();
        setPosition(idea, position);
        model().getUndoStack().push(new Change() {
            @Override
            public String getDescription() { return "Reordered " + idea.getKey(); }

            @Override
            public void undo() { setPosition(idea, previous); }

            @Override
            public void redo() { setPosition(idea, position); }
        });
    }

    private boolean isAlreadyBelow(Idea above, IdeaStatus status, Idea idea) {
        List<Idea> column = model().getColumn(status);
        int place = column.indexOf(idea);
        return place >= 0 && above == (place == 0 ? null : column.get(place - 1));
    }

    private void setPosition(Idea idea, double position) {
        app.getIdeaDao().updatePosition(idea, position);
        idea.setPosition(position);
        model().fireChanged();
    }

    /** Finds a position between a card and the one below it. */
    private double positionBelow(Idea above, IdeaStatus status, Idea moving) {
        List<Idea> column = model().getColumn(status);
        column.remove(moving);
        int index = above == null ? -1 : column.indexOf(above);
        if (index < 0) {
            return topOfColumn(status, moving);
        }
        if (index == column.size() - 1) {
            return above.getPosition() + 1;
        }
        double next = column.get(index + 1).getPosition();
        if (next - above.getPosition() > SMALLEST_GAP) {
            return (above.getPosition() + next) / 2;
        }
        // Many moves to the same spot used up the space. Number the column again from 0.
        inTransaction(() -> {
            for (int i = 0; i < column.size(); i++) {
                app.getIdeaDao().updatePosition(column.get(i), i);
            }
        });
        for (int i = 0; i < column.size(); i++) {
            column.get(i).setPosition(i);
        }
        return index + 0.5;
    }

    // Related ideas

    public void link(Idea a, Idea b) {
        requireEditor();
        if (a == b) {
            throw new ValidationException("related", "An idea cannot be related to itself");
        }
        if (model().findLink(a, b) != null) {
            return;
        }
        IdeaLink link = new IdeaLink(a, b);
        inTransaction(() -> {
            app.getIdeaDao().insertLink(link);
            log(a, "updated", "Added related idea \"" + b.getTitle() + "\"");
        });
        model().getLinks().add(link);
        model().fireChanged();
    }

    public void unlink(Idea a, Idea b) {
        requireEditor();
        IdeaLink link = model().findLink(a, b);
        if (link == null) {
            return;
        }
        inTransaction(() -> {
            app.getIdeaDao().deleteLink(link);
            log(a, "updated", "Removed related idea \"" + b.getTitle() + "\"");
        });
        model().getLinks().remove(link);
        model().fireChanged();
    }

    /** Ideas that share labels or wording with this one and are not linked yet, best first. */
    public List<Idea> suggestRelated(Idea idea) {
        List<Idea> linked = model().getRelatedIdeas(idea);
        List<SimilarIdea> scored = new ArrayList<>();
        TitleSimilarity.Fingerprint title = TitleSimilarity.fingerprint(idea.getTitle());
        for (Idea other : model().getActiveIdeas()) {
            if (other == idea || linked.contains(other)) {
                continue;
            }
            double score = 2 * shared(idea.getTags(), other.getTags()) + 2 * shared(idea.getTopics(), other.getTopics())
                    + shared(idea.getPillars(), other.getPillars())
                    + (idea.getCategory() != null && idea.getCategory() == other.getCategory() ? 1 : 0)
                    + 4 * TitleSimilarity.score(title, TitleSimilarity.fingerprint(other.getTitle()));
            if (score >= 2.5) {
                scored.add(new SimilarIdea(other, score));
            }
        }
        List<SimilarIdea> best = MergeSort.sort(scored, Comparator.comparingDouble(SimilarIdea::score).reversed());
        return best.stream().limit(5).map(SimilarIdea::idea).toList();
    }

    private static int shared(List<?> a, List<?> b) {
        return LinearSearch.findAll(a, b::contains).size();
    }

    /** Puts an idea in exactly these collections. */
    public void setCollections(Idea idea, List<ContentCollection> chosen) {
        requireEditor();
        List<ContentCollection> collections = model().getCollections();
        List<List<Idea>> before = collections.stream().map(collection -> List.copyOf(collection.getIdeas())).toList();
        inTransaction(() -> {
            for (ContentCollection collection : collections) {
                boolean inside = collection.getIdeas().contains(idea);
                if (inside == chosen.contains(collection)) {
                    continue;
                }
                if (inside) {
                    collection.getIdeas().remove(idea);
                } else {
                    collection.getIdeas().add(idea);
                }
                app.getLabelDao().saveCollectionItems(collection);
                log(idea, "updated", (inside ? "Removed from" : "Added to") + " collection \"" + collection.getName() + "\"");
            }
        }, () -> {
            for (int i = 0; i < collections.size(); i++) {
                collections.get(i).getIdeas().clear();
                collections.get(i).getIdeas().addAll(before.get(i));
            }
        });
        model().fireChanged();
    }

    // History and recently viewed

    public List<ActivityLog> getHistory(Idea idea) {
        return app.getPlanningDao().findActivity(workspaceId(), ItemKind.IDEA.name(), idea.getId());
    }

    /** Remembers that the user opened an idea. */
    public void recordView(Idea idea) {
        app.getIdeaDao().recordView(userId(), idea);
        model().getRecentlyViewed().add(idea);
    }

    // Saved versions

    public List<ContentDraft> getDrafts(Idea idea) {
        return app.getIdeaDao().findDrafts(idea);
    }

    /** Keeps a copy of a text field as it is now. */
    public ContentDraft saveDraft(Idea idea, DraftField field, String label) {
        requireEditor();
        if (idea.getDraftText(field).isBlank()) {
            throw new ValidationException("draft", "Write something in the " + field.getLabel().toLowerCase() + " before saving a version");
        }
        ContentDraft draft = new ContentDraft();
        draft.setIdeaId(idea.getId());
        draft.setField(field);
        draft.setLabel(label.trim());
        draft.setBody(idea.getDraftText(field));
        app.getIdeaDao().insertDraft(draft);
        return draft;
    }

    /** Brings back an old version. The text it replaces is saved first, so nothing is lost. */
    public void restoreDraft(Idea idea, ContentDraft draft) {
        requireEditor();
        String current = idea.getDraftText(draft.getField());
        boolean alreadySaved = getDrafts(idea).stream().anyMatch(other -> other.getField() == draft.getField() && other.getBody().equals(current));
        if (!current.isBlank() && !alreadySaved) {
            saveDraft(idea, draft.getField(), "Before restoring");
        }
        change(List.of(idea), i -> i.setDraftText(draft.getField(), draft.getBody()), null,
                "Restored a version of the " + draft.getField().getLabel().toLowerCase());
    }

    public void deleteDraft(ContentDraft draft) {
        requireEditor();
        app.getIdeaDao().deleteDraft(draft);
    }

    // Templates

    /** A new unsaved idea filled in from a template. */
    public Idea draftFrom(IdeaTemplate template) {
        Idea draft = new Idea(template.getContent());
        draft.setId(0);
        draft.setTitle("");
        return draft;
    }

    /** Saves an idea's reusable parts. Dates and links to other records are left out. */
    public IdeaTemplate saveAsTemplate(Idea idea, String name, String description) {
        Idea content = new Idea(idea);
        content.setStatus(IdeaStatus.INBOX);
        content.setPreviousStatus(null);
        content.setDueDate(null);
        content.setPublishDate(null);
        content.setPublishedAt(null);
        content.setTags(List.of());
        content.setPillars(List.of());
        content.setTopics(List.of());
        content.setCampaigns(List.of());
        content.setResources(List.of());
        content.setResearch(List.of());
        IdeaTemplate template = new IdeaTemplate();
        template.setContent(content);
        return saveTemplate(template, name, description);
    }

    /** Adds a template, or updates it when it already has an ID. */
    public IdeaTemplate saveTemplate(IdeaTemplate template, String name, String description) {
        requireEditor();
        Validator validator = new Validator();
        String cleanName = validator.required(name, "name", "Name", 100);
        for (IdeaTemplate other : model().getTemplates()) {
            validator.check(other == template || !other.getName().equalsIgnoreCase(cleanName), "name",
                    "A template named \"" + cleanName + "\" already exists");
        }
        validator.throwIfInvalid();
        boolean isNew = template.getId() == 0;
        String oldName = template.getName();
        String oldDescription = template.getDescription();
        inTransaction(() -> {
            template.setName(cleanName);
            template.setDescription(description.trim());
            template.touch();
            if (isNew) {
                app.getIdeaDao().insertTemplate(template, workspaceId());
            } else {
                app.getIdeaDao().updateTemplate(template);
            }
        }, () -> {
            template.setName(oldName);
            template.setDescription(oldDescription);
        });
        if (isNew) {
            model().getTemplates().add(template);
        }
        model().getTemplates().sort(Comparator.comparing(IdeaTemplate::getName, String.CASE_INSENSITIVE_ORDER));
        model().fireChanged();
        return template;
    }

    public void deleteTemplate(IdeaTemplate template) {
        requireEditor();
        app.getIdeaDao().deleteTemplate(template);
        model().getTemplates().remove(template);
        model().fireChanged();
    }

    // Saved views

    public SavedView saveView(SavedView.Scope scope, String name, String query) {
        Validator validator = new Validator();
        String cleanName = validator.required(name, "name", "Name", 60);
        for (SavedView other : model().getSavedViews()) {
            validator.check(other.getScope() != scope || !other.getName().equalsIgnoreCase(cleanName), "name",
                    "You already have a saved view named \"" + cleanName + "\"");
        }
        validator.throwIfInvalid();
        SavedView view = new SavedView();
        view.setScope(scope);
        view.setName(cleanName);
        view.setQuery(query);
        app.getPlanningDao().insert(view, workspaceId(), userId());
        model().getSavedViews().add(view);
        model().fireChanged();
        return view;
    }

    public void deleteView(SavedView view) {
        app.getPlanningDao().delete(view);
        model().getSavedViews().remove(view);
        model().fireChanged();
    }
}
