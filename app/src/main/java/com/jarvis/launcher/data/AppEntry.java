package com.jarvis.launcher.data;

import android.graphics.drawable.Drawable;

public class AppEntry {
    public final String packageName;
    public final String activityName;
    public final String originalLabel;
    public String displayLabel;
    public String category;
    public Drawable icon;
    public boolean isHidden;
    public boolean isFavorite;

    public AppEntry(String packageName, String activityName, String originalLabel, String displayLabel, String category, Drawable icon) {
        this.packageName = packageName;
        this.activityName = activityName;
        this.originalLabel = originalLabel;
        this.displayLabel = displayLabel;
        this.category = category;
        this.icon = icon;
    }

    public String getInitials() {
        String src = displayLabel != null && !displayLabel.trim().isEmpty() ? displayLabel.trim() : "?";
        String[] parts = src.split("\\s+");
        if (parts.length >= 2 && parts[0].length() > 0 && parts[1].length() > 0) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        }
        return src.substring(0, Math.min(2, src.length())).toUpperCase();
    }
}
