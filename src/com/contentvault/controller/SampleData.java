package com.contentvault.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Consumer;

import com.contentvault.model.Campaign;
import com.contentvault.model.CampaignStatus;
import com.contentvault.model.Category;
import com.contentvault.model.ContentCollection;
import com.contentvault.model.ContentFormat;
import com.contentvault.model.ContentPillar;
import com.contentvault.model.Idea;
import com.contentvault.model.IdeaStatus;
import com.contentvault.model.Label;
import com.contentvault.model.LabelColor;
import com.contentvault.model.Objective;
import com.contentvault.model.Platform;
import com.contentvault.model.Priority;
import com.contentvault.model.ResearchRecord;
import com.contentvault.model.ResearchType;
import com.contentvault.model.Resource;
import com.contentvault.model.ResourceType;
import com.contentvault.model.Tag;

/**
 * Fills a new workspace with example content when someone asks for it. The
 * examples are ordinary records: they can be edited and deleted like any other.
 */
public class SampleData {

    private final AppContext app;
    private final LocalDate today = LocalDate.now();

    public SampleData(AppContext app) {
        this.app = app;
    }

    public void add() {
        app.getDatabase().inTransaction(this::addAll);
        app.getModel().getUndoStack().clear(); // The first undo should not take the examples apart.
    }

    private void addAll() {
        Category tutorials = label(new Category(), "Tutorials", LabelColor.BLUE, "Step-by-step lessons");
        tutorials.setIcon("graduation-cap");
        Category stories = label(new Category(), "Stories", LabelColor.PINK, "Personal experience and lessons learned");
        stories.setIcon("book-open");
        Category reviews = label(new Category(), "Reviews", LabelColor.AMBER, "Honest opinions on tools");
        reviews.setIcon("star");
        ContentPillar teach = label(new ContentPillar(), "Teach", LabelColor.TEAL, "Help people do something new");
        ContentPillar behind = label(new ContentPillar(), "Behind the scenes", LabelColor.VIOLET, "Show how the work is made");
        Tag beginner = label(new Tag(), "beginner", LabelColor.GREEN, "");
        Tag audio = label(new Tag(), "audio", LabelColor.ORANGE, "");
        Tag workflow = label(new Tag(), "workflow", LabelColor.SKY, "");
        Campaign launch = new Campaign();
        launch.setGoal("Bring 500 people to the free recording course");
        launch.setStatus(CampaignStatus.ACTIVE);
        launch.setStartDate(today.minusDays(5));
        launch.setEndDate(today.plusDays(25));
        label(launch, "Course launch", LabelColor.RED, "Everything that points to the new course");

        idea("What I got wrong in my first year", IdeaStatus.PUBLISHED, 24, idea -> {
            idea.setCategory(stories);
            idea.setPlatform(Platform.LINKEDIN);
            idea.setFormat(ContentFormat.TEXT_POST);
            idea.setPillars(List.of(behind));
            idea.setPublishDate(today.minusDays(10));
        });
        idea("Five editing shortcuts I use every day", IdeaStatus.IN_PRODUCTION, 12, idea -> {
            idea.setPriority(Priority.URGENT);
            idea.setCategory(tutorials);
            idea.setPlatform(Platform.TIKTOK);
            idea.setFormat(ContentFormat.SHORT_VIDEO);
            idea.setPillars(List.of(teach));
            idea.setTags(List.of(workflow));
            idea.setCaption("Save this for your next edit. Which one did you not know?");
            idea.setEffortHours(3);
            idea.setDueDate(today.plusDays(1));
            idea.setPublishDate(today.plusDays(1));
        });
        Idea comparison = idea("Free or paid: which editor should beginners pick?", IdeaStatus.RESEARCHING, 9, idea -> {
            idea.setDescription("Compare what beginners actually use, not the feature lists.");
            idea.setPriority(Priority.LOW);
            idea.setCategory(reviews);
            idea.setPlatform(Platform.BLOG);
            idea.setFormat(ContentFormat.ARTICLE);
            idea.setTags(List.of(beginner));
            idea.setEffortHours(8);
        });
        Idea routine = idea("My two-hour weekly planning routine", IdeaStatus.READY, 6, idea -> {
            idea.setDescription("How one Sunday session fills the whole week with content.");
            idea.setPriority(Priority.MEDIUM);
            idea.setCategory(stories);
            idea.setPlatform(Platform.NEWSLETTER);
            idea.setFormat(ContentFormat.NEWSLETTER_ISSUE);
            idea.setObjective(Objective.COMMUNITY);
            idea.setPillars(List.of(behind));
            idea.setTags(List.of(workflow));
            idea.setEffortHours(2);
            idea.setPublishDate(today.plusDays(2));
            idea.setPublishTime(LocalTime.of(8, 30));
        });
        idea("Answer the ten questions people ask most", IdeaStatus.BACKLOG, 3, idea -> {
            idea.setPriority(Priority.MEDIUM);
            idea.setPlatform(Platform.INSTAGRAM);
            idea.setFormat(ContentFormat.CAROUSEL);
            idea.setCampaigns(List.of(launch));
            idea.setTags(List.of(beginner));
        });
        Idea microphone = idea("Get clean sound with a cheap microphone", IdeaStatus.DEVELOPING, 1, idea -> {
            idea.setDescription("Three small changes that make a budget microphone sound far better than its price.");
            idea.setPriority(Priority.HIGH);
            idea.setCategory(tutorials);
            idea.setPlatform(Platform.YOUTUBE);
            idea.setFormat(ContentFormat.LONG_VIDEO);
            idea.setObjective(Objective.EDUCATION);
            idea.setPillars(List.of(teach));
            idea.setTags(List.of(beginner, audio));
            idea.setCampaigns(List.of(launch));
            idea.setTopics(List.of(app.organization().findOrAddTopic("Audio", null)));
            idea.setTargetAudience("People recording their first videos at home");
            idea.setAudienceProblem("Their recordings sound hollow and they think they need expensive gear");
            idea.setCoreMessage("The room and the distance matter more than the microphone");
            idea.setAngle("Same microphone, three positions, played back to back");
            idea.setHook("This microphone costs less than lunch. Listen to it now, and again in five minutes.");
            idea.setAlternativeHooks(List.of("You don't need a new microphone. You need a blanket.", "I recorded this twice. Guess which one is the cheap one."));
            idea.setTalkingPoints(List.of("Move it closer: a hand's width from the mouth", "Soften the room with a blanket or a wardrobe", "Set the level so the loudest word stays below red"));
            idea.setOutline("1. Bad recording, no explanation\n2. Move closer\n3. Soften the room\n4. Set the level\n5. Play both versions");
            idea.setEffortHours(6);
            idea.setDueDate(today.plusDays(3));
            idea.setPublishDate(today.plusDays(6));
            idea.setPublishTime(LocalTime.of(18, 0));
        });
        idea("Show the desk before and after a filming day", IdeaStatus.INBOX, 0, idea -> { });
        idea("Interview a listener who started last month", IdeaStatus.INBOX, 0, idea -> { });

        addLibrary(microphone, comparison, audio);
        app.ideas().link(microphone, comparison);
        ContentCollection collection = label(new ContentCollection(), "Start here", LabelColor.TEAL, "What new followers should see first");
        app.organization().addToCollection(collection, List.of(microphone, routine, comparison));
        app.getModel().fireChanged();
    }

    private void addLibrary(Idea microphone, Idea comparison, Tag audio) {
        ResearchRecord notes = new ResearchRecord();
        notes.setType(ResearchType.CASE_STUDY);
        notes.setTitle("Recording test: one room, three distances");
        notes.setSource("Own test");
        notes.setDescription("The same sentence recorded at 10, 30 and 60 cm.");
        notes.setKeyFindings(List.of("At 60 cm the room is louder than the voice", "A blanket behind the speaker removes most of the echo"));
        notes.setTags(List.of(audio));
        ResearchRecord saved = app.research().create(notes);
        app.ideas().update(microphone, idea -> idea.getResearch().add(saved));

        Resource hook = new Resource();
        hook.setType(ResourceType.HOOK);
        hook.setTitle("Price comparison opener");
        hook.setBody("This costs less than lunch. Here is why I would still pick it.");
        Resource savedHook = app.library().create(hook);
        app.library().setIdeas(savedHook, List.of(microphone, comparison));
    }

    private <T extends Label> T label(T label, String name, LabelColor color, String description) {
        label.setName(name);
        label.setColor(color);
        label.setDescription(description);
        return app.organization().add(label);
    }

    /** Spreads the ideas over the past weeks, so the charts have something to show. Add the oldest first, like in real use. */
    private Idea idea(String title, IdeaStatus status, int daysOld, Consumer<Idea> details) {
        Idea draft = new Idea(title);
        details.accept(draft);
        Idea idea = app.ideas().create(draft);
        app.ideas().update(idea, i -> {
            i.changeStatus(status);
            LocalDateTime added = LocalDateTime.now().minusDays(daysOld);
            i.setCreatedAt(added);
            if (status == IdeaStatus.PUBLISHED) {
                i.setPublishedAt(added.plusDays(14));
            }
        });
        return idea;
    }
}
