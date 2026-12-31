package com.contentvault.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.contentvault.algorithm.BinarySearch;
import com.contentvault.algorithm.LinearSearch;
import com.contentvault.algorithm.MergeSort;
import com.contentvault.structure.RecentQueue;
import com.contentvault.structure.UndoStack;

/**
 * Everything in the open workspace, held in memory. Screens read from here and
 * are told when something changes. Controllers are the only ones that change it.
 */
public class VaultModel {

    private static final int RECENT_LIMIT = 10;
    private static final int ACTIVITY_LIMIT = 200;

    private final Workspace workspace;

    /** In ID order, because new ideas get the highest ID and join at the end. */
    private final List<Idea> ideas = new ArrayList<>();
    private final List<Resource> resources = new ArrayList<>();
    private final List<ResearchRecord> research = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final List<Tag> tags = new ArrayList<>();
    private final List<ContentPillar> pillars = new ArrayList<>();
    private final List<Topic> topics = new ArrayList<>();
    private final List<ContentCollection> collections = new ArrayList<>();
    private final List<Campaign> campaigns = new ArrayList<>();
    private final List<CalendarEntry> entries = new ArrayList<>();
    private final List<IdeaTemplate> templates = new ArrayList<>();
    private final List<SavedView> savedViews = new ArrayList<>();
    private final List<IdeaLink> links = new ArrayList<>();

    /** Newest first. A linked list adds at the front without shifting the rest. */
    private final LinkedList<ActivityLog> activity = new LinkedList<>();
    private final RecentQueue<Idea> recentlyAdded = new RecentQueue<>(RECENT_LIMIT);
    private final RecentQueue<Idea> recentlyViewed = new RecentQueue<>(RECENT_LIMIT);
    private final UndoStack undoStack = new UndoStack();

    private final List<Runnable> listeners = new ArrayList<>();

    /** Sorted copies for binary search. Built when first needed and dropped on every change. */
    private List<Idea> ideasByTitle;
    private final Map<IdeaDate, List<Idea>> ideasByDate = new EnumMap<>(IdeaDate.class);

    public VaultModel(Workspace workspace) {
        this.workspace = workspace;
    }

    public Workspace getWorkspace() { return workspace; }
    public List<Idea> getIdeas() { return ideas; }
    public List<Resource> getResources() { return resources; }
    public List<ResearchRecord> getResearch() { return research; }
    public List<Category> getCategories() { return categories; }
    public List<Tag> getTags() { return tags; }
    public List<ContentPillar> getPillars() { return pillars; }
    public List<Topic> getTopics() { return topics; }
    public List<ContentCollection> getCollections() { return collections; }
    public List<Campaign> getCampaigns() { return campaigns; }
    public List<CalendarEntry> getEntries() { return entries; }
    public List<IdeaTemplate> getTemplates() { return templates; }
    public List<SavedView> getSavedViews() { return savedViews; }
    public List<IdeaLink> getLinks() { return links; }
    public LinkedList<ActivityLog> getActivity() { return activity; }
    public RecentQueue<Idea> getRecentlyAdded() { return recentlyAdded; }
    public RecentQueue<Idea> getRecentlyViewed() { return recentlyViewed; }
    public UndoStack getUndoStack() { return undoStack; }

    // Change notification

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    /** Called by controllers after every change so that open screens refresh. */
    public void fireChanged() {
        ideasByTitle = null;
        ideasByDate.clear();
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    /** Adds a history entry at the front and drops the oldest when the list is full. */
    public void addActivity(ActivityLog log) {
        activity.addFirst(log);
        if (activity.size() > ACTIVITY_LIMIT) {
            activity.removeLast();
        }
    }

    // Lookups

    /** Finds an idea by ID with binary search, since the list is in ID order. */
    public Idea findIdea(int id) {
        int index = BinarySearch.indexOf(ideas, idea -> Integer.compare(idea.getId(), id));
        return index < 0 ? null : ideas.get(index);
    }

    /** Ideas that are not in the trash. */
    public List<Idea> getExistingIdeas() {
        return LinearSearch.findAll(ideas, idea -> !idea.isTrashed());
    }

    /** Ideas that are neither in the trash nor archived. */
    public List<Idea> getActiveIdeas() {
        return LinearSearch.findAll(ideas, Idea::isActive);
    }

    /** One board column, in the order people arranged it. */
    public List<Idea> getColumn(IdeaStatus status) {
        List<Idea> column = LinearSearch.findAll(ideas, idea -> idea.getStatus() == status && !idea.isTrashed());
        return MergeSort.sort(column, Comparator.comparingDouble(Idea::getPosition).thenComparingInt(Idea::getId));
    }

    /** Existing ideas sorted by title, ready for binary search. */
    public List<Idea> getIdeasByTitle() {
        if (ideasByTitle == null) {
            ideasByTitle = MergeSort.sort(getExistingIdeas(), Comparator.comparing(idea -> idea.getTitle().toLowerCase()));
        }
        return Collections.unmodifiableList(ideasByTitle);
    }

    /** Existing ideas that have this date, sorted by it, ready for binary search. */
    public List<Idea> getIdeasByDate(IdeaDate kind) {
        return Collections.unmodifiableList(ideasByDate.computeIfAbsent(kind, key -> {
            Function<Idea, LocalDate> date = key::of;
            List<Idea> dated = LinearSearch.findAll(ideas, idea -> !idea.isTrashed() && date.apply(idea) != null);
            return MergeSort.sort(dated, Comparator.comparing(date));
        }));
    }

    public List<Idea> getRelatedIdeas(Idea idea) {
        List<Idea> related = new ArrayList<>();
        for (IdeaLink link : links) {
            if (link.connects(idea) && !link.other(idea).isTrashed()) {
                related.add(link.other(idea));
            }
        }
        return related;
    }

    public IdeaLink findLink(Idea a, Idea b) {
        for (IdeaLink link : links) {
            if (link.connects(a) && link.connects(b)) {
                return link;
            }
        }
        return null;
    }

    public List<ContentCollection> getCollectionsOf(Idea idea) {
        return LinearSearch.findAll(collections, collection -> collection.getIdeas().contains(idea));
    }

    public List<ContentCollection> getCollectionsOf(Resource resource) {
        return LinearSearch.findAll(collections, collection -> collection.getResources().contains(resource));
    }

    /** Ideas that use a resource. The link is stored on the idea, so this direction is looked up. */
    public List<Idea> getIdeasUsing(Resource resource) {
        return LinearSearch.findAll(ideas, idea -> !idea.isTrashed() && idea.getResources().contains(resource));
    }

    public List<Idea> getIdeasUsing(ResearchRecord record) {
        return LinearSearch.findAll(ideas, idea -> !idea.isTrashed() && idea.getResearch().contains(record));
    }

    public List<Idea> getIdeasIn(Campaign campaign) {
        return LinearSearch.findAll(ideas, idea -> !idea.isTrashed() && idea.getCampaigns().contains(campaign));
    }

    /** Active ideas carrying a label. Matches the list that opens when someone clicks the count. */
    public int countActiveIdeas(Label label) {
        return LinearSearch.findAll(ideas, idea -> idea.isActive() && (idea.getCategory() == label
                || idea.getTags().contains(label) || idea.getPillars().contains(label)
                || idea.getTopics().contains(label) || idea.getCampaigns().contains(label))).size();
    }

    /** Ideas, resources and research together. */
    public List<VaultItem> getAllItems() {
        List<VaultItem> items = new ArrayList<>(ideas);
        items.addAll(resources);
        items.addAll(research);
        return items;
    }

    public static <T> List<T> withoutTrashed(List<T> items) {
        return LinearSearch.findAll(items, item -> !((VaultItem) item).isTrashed());
    }
}
