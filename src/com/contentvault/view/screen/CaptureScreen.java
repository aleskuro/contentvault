package com.contentvault.view.screen;

import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;

import com.contentvault.model.Idea;
import com.contentvault.model.VaultModel;
import com.contentvault.view.MainFrame;
import com.contentvault.view.Page;
import com.contentvault.view.Screen;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Dates;
import com.contentvault.view.component.Fields;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.Texts;
import com.contentvault.view.idea.CapturePanel;
import com.contentvault.view.idea.IdeaRows;

/** Writes down ideas as fast as they come. */
public class CaptureScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final CapturePanel capture;
    private final JPanel recent = Panels.column(6);

    public CaptureScreen(MainFrame window) {
        super(window, "Quick Capture");
        addAction(Buttons.quiet("Open inbox", "inbox", () -> window.show(Page.INBOX)));
        capture = new CapturePanel(window, window::openIdea);
        JButton save = Buttons.primary("Save to inbox", null, this::save);
        save.setEnabled(canEdit());
        Fields.onKey(capture, "ctrl ENTER", this::save);
        capture.add(Panels.wrap(8, save));
        JPanel page = Panels.column(22, new Card(new ColumnLayout(0), capture), recent);
        Panels.pad(page, 24, 28, 32, 28);
        setContent(Panels.scroll(page));
    }

    private void save() {
        if (window.run(capture::save)) {
            capture.getTextBox().getArea().requestFocusInWindow();
        }
    }

    @Override
    protected void update() {
        List<Idea> newest = VaultModel.withoutTrashed(model().getRecentlyAdded().newestFirst());
        recent.removeAll();
        recent.add(Texts.heading("Recently added"));
        recent.add(IdeaRows.of(window, newest, idea -> idea.getStatus().getLabel() + "  ·  " + Dates.ago(idea.getCreatedAt()),
                "What you save shows up here."));
        revalidate();
        repaint();
    }
}
