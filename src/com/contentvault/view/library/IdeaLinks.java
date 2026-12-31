package com.contentvault.view.library;

import java.util.List;
import java.util.function.Consumer;

import com.contentvault.model.Idea;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.MultiField;
import com.contentvault.view.component.ShapeIcon;

/** The field that connects a resource or research record to ideas. */
public final class IdeaLinks {

    private IdeaLinks() {
    }

    public static MultiField<Idea> create(MainFrame window, Consumer<List<Idea>> whenChanged) {
        return new MultiField<>(() -> window.getApp().getModel().getExistingIdeas(), Idea::getTitle,
                idea -> ShapeIcon.status(idea.getStatus()), "Link an idea").onChange(whenChanged).onOpen(window::openIdea);
    }
}
