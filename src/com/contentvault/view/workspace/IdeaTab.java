package com.contentvault.view.workspace;

import java.awt.Component;

import javax.swing.JPanel;

import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Panels;

/** One tab of the idea page. */
public abstract class IdeaTab extends JPanel {

    private static final long serialVersionUID = 1L;

    protected final transient IdeaEditor editor;

    protected IdeaTab(IdeaEditor editor, Component... sections) {
        super(new ColumnLayout(26));
        this.editor = editor;
        setOpaque(false);
        Panels.pad(this, 22, 28, 40, 28);
        for (Component section : sections) {
            add(section);
        }
    }

    /** Shows the current data. Text fields are refreshed by the automatic saving instead. */
    public abstract void refresh();
}
