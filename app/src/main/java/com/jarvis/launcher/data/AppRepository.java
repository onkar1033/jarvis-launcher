package com.jarvis.launcher.data;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import com.jarvis.launcher.core.LauncherPrefs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AppRepository {
    private final Context context;
    private final LauncherPrefs prefs;
    private final List<AppEntry> cache = new ArrayList<>();
    private final String selfPkg;

    public AppRepository(Context context, LauncherPrefs prefs) {
        this.context = context.getApplicationContext();
        this.prefs = prefs;
        this.selfPkg = this.context.getPackageName();
    }

    public synchronized List<AppEntry> getAllApps() {
        if (cache.isEmpty()) reload();
        return new ArrayList<>(cache);
    }

    public synchronized void reload() {
        PackageManager pm = context.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolved;
        try {
            resolved = pm.queryIntentActivities(main, 0);
        } catch (Exception e) {
            resolved = Collections.emptyList();
        }

        Map<String, String> customLabels = prefs.getCustomLabels();
        Map<String, String> customCats = prefs.getCustomCategories();
        Set<String> hidden = prefs.getHiddenApps();
        List<String> favs = prefs.getFavorites();

        List<AppEntry> fresh = new ArrayList<>();
        Set<String> seenPkg = new LinkedHashSet<>();

        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg == null || pkg.equals(selfPkg) || seenPkg.contains(pkg)) continue;
            seenPkg.add(pkg);

            String origLabel = String.valueOf(ri.loadLabel(pm)).trim();
            if (origLabel.isEmpty()) origLabel = pkg;
            String display = customLabels.containsKey(pkg) ? customLabels.get(pkg) : origLabel;
            String cat = customCats.containsKey(pkg) ? customCats.get(pkg) : guessCategory(ri.activityInfo, origLabel, pkg);
            Drawable icon = null;
            try { icon = ri.loadIcon(pm); } catch (Exception ignored) {}

            AppEntry entry = new AppEntry(pkg, ri.activityInfo.name, origLabel, display, cat, icon);
            entry.isHidden = hidden.contains(pkg);
            entry.isFavorite = favs.contains(pkg);
            fresh.add(entry);
        }

        fresh.sort(Comparator.comparing(a -> a.displayLabel.toLowerCase(Locale.US)));

        cache.clear();
        cache.addAll(fresh);

        // Auto-seed sensible dock favorites on very first launch
        if (!prefs.isPinnedInitialized() && !cache.isEmpty()) {
            List<String> seed = new ArrayList<>();
            String[] preferredKeywords = {
                "phone", "dial", "call", "contact", "message", "sms", "whatsapp", "telegram",
                "camera", "chrome", "browser", "youtube", "music", "spotify", "map", "settings"
            };
            for (String kw : preferredKeywords) {
                if (seed.size() >= 8) break;
                for (AppEntry e : cache) {
                    if (seed.contains(e.packageName)) continue;
                    String low = (e.originalLabel + " " + e.packageName).toLowerCase(Locale.US);
                    if (low.contains(kw)) {
                        seed.add(e.packageName);
                        break;
                    }
                }
            }
            for (AppEntry e : cache) {
                if (seed.size() >= 8) break;
                if (!seed.contains(e.packageName)) seed.add(e.packageName);
            }
            prefs.setFavorites(seed);
            prefs.recordPinnedInitialized();
            syncFlags();
        }
    }

    public synchronized void syncFlags() {
        Map<String, String> customLabels = prefs.getCustomLabels();
        Map<String, String> customCats = prefs.getCustomCategories();
        Set<String> hidden = prefs.getHiddenApps();
        List<String> favs = prefs.getFavorites();
        for (AppEntry e : cache) {
            e.displayLabel = customLabels.containsKey(e.packageName) ? customLabels.get(e.packageName) : e.originalLabel;
            if (customCats.containsKey(e.packageName)) e.category = customCats.get(e.packageName);
            e.isHidden = hidden.contains(e.packageName);
            e.isFavorite = favs.contains(e.packageName);
        }
        cache.sort(Comparator.comparing(a -> a.displayLabel.toLowerCase(Locale.US)));
    }

    public synchronized List<AppEntry> getVisibleApps(boolean includeHidden) {
        if (cache.isEmpty()) reload();
        List<AppEntry> out = new ArrayList<>();
        for (AppEntry e : cache) {
            if (includeHidden || !e.isHidden) out.add(e);
        }
        return out;
    }

    public synchronized List<AppEntry> getFavoriteApps() {
        if (cache.isEmpty()) reload();
        List<String> favs = prefs.getFavorites();
        List<AppEntry> out = new ArrayList<>();
        for (String pkg : favs) {
            for (AppEntry e : cache) {
                if (e.packageName.equals(pkg)) {
                    out.add(e);
                    break;
                }
            }
        }
        if (out.isEmpty()) {
            for (int i = 0; i < Math.min(6, cache.size()); i++) out.add(cache.get(i));
        }
        return out;
    }

    public synchronized List<AppEntry> getRecentApps(int limit) {
        if (cache.isEmpty()) reload();
        List<String> rec = prefs.getRecents();
        List<AppEntry> out = new ArrayList<>();
        for (String pkg : rec) {
            for (AppEntry e : cache) {
                if (e.packageName.equals(pkg) && !e.isHidden) {
                    out.add(e);
                    break;
                }
            }
            if (out.size() >= limit) break;
        }
        return out;
    }

    public synchronized List<String> getCategories(boolean includeHidden) {
        Set<String> cats = new LinkedHashSet<>();
        cats.add("ALL");
        for (AppEntry e : getVisibleApps(includeHidden)) {
            if (e.category != null && !e.category.isEmpty()) cats.add(e.category);
        }
        return new ArrayList<>(cats);
    }

    public synchronized AppEntry findByPackage(String pkg) {
        for (AppEntry e : cache) {
            if (e.packageName.equals(pkg)) return e;
        }
        return null;
    }

    public synchronized AppEntry findBestMatch(String query) {
        if (query == null) return null;
        String q = query.trim().toLowerCase(Locale.US);
        if (q.isEmpty()) return null;
        AppEntry starts = null;
        AppEntry contains = null;
        for (AppEntry e : getVisibleApps(true)) {
            String name = e.displayLabel.toLowerCase(Locale.US);
            String orig = e.originalLabel.toLowerCase(Locale.US);
            if (name.equals(q) || orig.equals(q)) return e;
            if (starts == null && (name.startsWith(q) || orig.startsWith(q))) starts = e;
            if (contains == null && (name.contains(q) || orig.contains(q))) contains = e;
        }
        return starts != null ? starts : contains;
    }

    public boolean launch(AppEntry entry) {
        if (entry == null) return false;
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setComponent(new ComponentName(entry.packageName, entry.activityName));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            context.startActivity(i);
            prefs.pushRecent(entry.packageName);
            return true;
        } catch (Exception e) {
            return launchPackage(entry.packageName);
        }
    }

    public boolean launchPackage(String pkg) {
        try {
            Intent i = context.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            context.startActivity(i);
            prefs.pushRecent(pkg);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String guessCategory(ActivityInfo ai, String label, String pkg) {
        if (ai.applicationInfo != null) {
            int cat = ai.applicationInfo.category;
            if (cat == ApplicationInfo.CATEGORY_GAME) return "GAMES";
            if (cat == ApplicationInfo.CATEGORY_AUDIO || cat == ApplicationInfo.CATEGORY_VIDEO) return "MEDIA";
            if (cat == ApplicationInfo.CATEGORY_IMAGE) return "MEDIA";
            if (cat == ApplicationInfo.CATEGORY_SOCIAL) return "COMMS";
            if (cat == ApplicationInfo.CATEGORY_PRODUCTIVITY) return "WORK";
            if (cat == ApplicationInfo.CATEGORY_MAPS) return "NAV";
            if (cat == ApplicationInfo.CATEGORY_NEWS) return "INTEL";
        }
        String low = (label + " " + pkg).toLowerCase(Locale.US);
        if (low.contains("phone") || low.contains("dial") || low.contains("whatsapp") || low.contains("telegram")
            || low.contains("mail") || low.contains("gmail") || low.contains("sms") || low.contains("message")
            || low.contains("insta") || low.contains("twitter") || low.contains("discord") || low.contains("slack")) {
            return "COMMS";
        }
        if (low.contains("camera") || low.contains("photo") || low.contains("gallery") || low.contains("youtube")
            || low.contains("spotify") || low.contains("music") || low.contains("netflix") || low.contains("video")) {
            return "MEDIA";
        }
        if (low.contains("map") || low.contains("uber") || low.contains("ola") || low.contains("gps")
            || low.contains("waze") || low.contains("travel")) {
            return "NAV";
        }
        if (low.contains("pay") || low.contains("bank") || low.contains("upi") || low.contains("wallet")
            || low.contains("finance") || low.contains("money")) {
            return "FINANCE";
        }
        if (low.contains("chrome") || low.contains("browser") || low.contains("firefox") || low.contains("brave")
            || low.contains("drive") || low.contains("docs") || low.contains("sheets") || low.contains("office")
            || low.contains("note") || low.contains("calc") || low.contains("clock") || low.contains("calendar")) {
            return "WORK";
        }
        if (low.contains("setting") || low.contains("file") || low.contains("tool") || low.contains("clean")
            || low.contains("system") || low.contains("security")) {
            return "SYSTEM";
        }
        return "APPS";
    }
}
