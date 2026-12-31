package com.contentvault.view.idea;

import javax.swing.Icon;

import com.contentvault.model.Idea;
import com.contentvault.model.Resource;
import com.contentvault.model.VaultItem;
import com.contentvault.view.component.ChoiceField;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.theme.Icons;
import com.contentvault.view.theme.Theme;

/** One picture for any kind of item, for lists that mix ideas, resources and research. */
public final class ItemIcons {

    private ItemIcons() {
    }

    public static Icon of(VaultItem item) {
        if (item instanceof Idea idea) {
            return ShapeIcon.status(idea.getStatus());
        } else if (item instanceof Resource resource) {
            return ChoiceField.iconOf(resource.getType());
        }
        return Icons.get("flask-conical", 14, Theme.color("secondary"));
    }
}
