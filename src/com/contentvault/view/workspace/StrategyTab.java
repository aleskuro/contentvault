package com.contentvault.view.workspace;

import com.contentvault.model.Idea;
import com.contentvault.model.Objective;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.idea.IdeaFields;

/** Who the content is for and what it should achieve. */
public class StrategyTab extends IdeaTab {

    private static final long serialVersionUID = 1L;

    private final ChoiceField<Objective> objective = ChoiceField.of(Objective.class, "No objective", true);

    public StrategyTab(IdeaEditor editor) {
        super(editor);
        objective.onChange(value -> editor.update(idea -> idea.setObjective(value)));
        IdeaFields.setEnabled(editor.canEdit(), objective);
        add(IdeaEditor.section("Content objective", "What should this piece achieve?", objective));
        add(IdeaEditor.section("Target audience", "Who is it for? The more specific, the easier the writing gets.",
                editor.textBox("For example: people who record their first podcast at home", 2, Idea::getTargetAudience, Idea::setTargetAudience)));
        add(IdeaEditor.section("Audience problem", "What are they struggling with before they see this?",
                editor.textBox("For example: their voice sounds hollow and they think they need better gear", 3,
                        Idea::getAudienceProblem, Idea::setAudienceProblem)));
        add(IdeaEditor.section("Core message", "The one thing they should remember.",
                editor.textBox("One sentence", 2, Idea::getCoreMessage, Idea::setCoreMessage)));
        add(IdeaEditor.section("Content angle", "What makes this different from what is already out there?",
                editor.textBox("For example: only free fixes, tested in a real bedroom", 3, Idea::getAngle, Idea::setAngle)));
    }

    @Override
    public void refresh() {
        objective.setValue(editor.getIdea().getObjective());
    }
}
