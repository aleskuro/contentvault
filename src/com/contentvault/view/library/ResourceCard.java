package com.contentvault.view.library;

import java.awt.Dimension;
import java.awt.GridBagLayout;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.contentvault.controller.LibraryController;
import com.contentvault.model.Resource;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Card;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.Texts;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** A library item as a tile: the image, the start of the text, or an icon. */
class ResourceCard extends Card {

    private static final long serialVersionUID = 1L;
    private static final int PREVIEW_HEIGHT = 108;

    ResourceCard(MainFrame window, Resource resource, Runnable open) {
        super(new ColumnLayout(8));
        add(createPreview(window, resource));
        JPanel title = Panels.with(new RowLayout(7));
        title.add(new JLabel(ChoiceField.iconOf(resource.getType())));
        title.add(Texts.strong(resource.getTitle()), RowLayout.GROW);
        int uses = com.contentvault.model.VaultModel.withoutTrashed(window.getApp().getModel().getIdeasUsing(resource)).size();
        add(title);
        add(Panels.sides(Texts.muted(ResourceText.summary(resource)), Texts.muted(uses == 0 ? "" : uses == 1 ? "1 idea" : uses + " ideas")));
        onClick(resource.getTitle(), open);
        Panels.pad(this, 8, 8, 10, 8);
    }

    private static JComponent createPreview(MainFrame window, Resource resource) {
        if (resource.getFile() != null && LibraryController.isDrawable(resource.getFile())) {
            return new ImageView(window.getApp().library().getPath(resource.getFile()), PREVIEW_HEIGHT, true);
        }
        JPanel box = new JPanel(new GridBagLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() { return new Dimension(100, PREVIEW_HEIGHT); }

            @Override
            protected void paintComponent(java.awt.Graphics graphics) {
                java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.color("well"));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g.dispose();
            }
        };
        String text = resource.getType().isLink() ? resource.getUrl() : resource.getBody();
        if (resource.getFile() == null && !text.isBlank()) {
            box.setLayout(new ColumnLayout(0));
            Panels.pad(box, 10, 12, 10, 12);
            box.add(new WrappedText(text, Theme.font(Theme.SMALL), Theme.color("secondary"), 5));
        } else {
            box.add(new JLabel(Icons.get(resource.getType().getIcon(), 28, Theme.color("placeholder"))));
        }
        return box;
    }
}
