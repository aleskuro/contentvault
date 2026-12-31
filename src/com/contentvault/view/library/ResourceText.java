package com.contentvault.view.library;

import com.contentvault.model.Resource;

/** Short descriptions of library items. */
public final class ResourceText {

    private ResourceText() {
    }

    /** For example "Image · 240 KB" or "Hook". */
    public static String summary(Resource resource) {
        String type = resource.getType().getLabel();
        return resource.getFile() == null ? type : type + " · " + size(resource.getFile().getSizeBytes());
    }

    public static String size(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double value = bytes / 1024.0;
        for (String unit : new String[] {"KB", "MB"}) {
            if (value < 1024) {
                return String.format(value < 10 ? "%.1f %s" : "%.0f %s", value, unit);
            }
            value /= 1024;
        }
        return String.format("%.1f GB", value);
    }
}
