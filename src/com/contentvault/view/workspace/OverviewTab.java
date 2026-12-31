package com.contentvault.view.workspace;

import java.util.function.IntConsumer;

import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.model.Idea;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.TileLayout;
import com.contentvault.view.component.VaultRow;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** The description, the notes and what is still missing. */
public class OverviewTab extends IdeaTab {

    private static final long serialVersionUID = 1L;

    private final JPanel checklist = Panels.with(new TileLayout(210, 3, 2));
    private final JLabel progress = Texts.muted("");
    private final transient IntConsumer openTab;

    /** @param openTab opens another tab by its number */
    public OverviewTab(IdeaEditor editor, IntConsumer openTab) {
        super(editor);
        this.openTab = openTab;
        add(IdeaEditor.section("Description", null, editor.textBox("What is this idea about, in a few sentences?", 4,
                Idea::getDescription, Idea::setDescription)));
        add(IdeaEditor.section("What is written so far", null, progress, checklist));
        add(IdeaEditor.section("Notes", null, editor.textBox("Loose thoughts, links, reminders. Nobody else needs to understand these.", 6,
                Idea::getNotes, Idea::setNotes)));
    }

    @Override
    public void refresh() {
        Idea idea = editor.getIdea();
        checklist.removeAll();
        int done = 0;
        done += part("Audience", !idea.getTargetAudience().isBlank(), 1);
        done += part("Core message", !idea.getCoreMessage().isBlank(), 1);
        done += part("Hook", !idea.getHook().isBlank(), 2);
        done += part("Outline", !idea.getOutline().isBlank(), 2);
        done += part("Script", !idea.getScript().isBlank(), 2);
        done += part("Caption", !idea.getCaption().isBlank(), 2);
        done += part("Call to action", !idea.getCallToAction().isBlank(), 2);
        done += part("Research", !idea.getResearch().isEmpty(), 3);
        done += part("Assets", !idea.getResources().isEmpty(), 4);
        progress.setText(done + " of " + checklist.getComponentCount());
    }

    private int part(String name, boolean done, int tab) {
        VaultRow row = new VaultRow(name + (done ? ", done" : ", missing"), () -> openTab.accept(tab));
        row.add(new JLabel(done ? Icons.get("circle-check", 14, Theme.color("success")) : Icons.get("circle-plus", 14, Theme.color("placeholder"))));
        row.add(done ? Texts.body(name) : Texts.muted(name), RowLayout.GROW);
        checklist.add(row);
        return done ? 1 : 0;
    }
}
