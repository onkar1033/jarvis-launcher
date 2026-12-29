package com.jarvis.launcher.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LauncherPrefs {
    private static final String PREF_NAME = "jarvis_launcher_prefs_v1";

    public static final String[] REACTOR_STYLES = {
        "STARK_HELMET", "QUANTUM_LATTICE", "MARK_VII", "MARK_VI_TRI",
        "MARK_I", "MARK_L_NANO", "ORBITAL", "MINIMAL_PULSE"
    };
    public static final String[] REACTOR_LABELS = {
        "Stark Helmet HUD", "Quantum Lattice", "Mark VII Radial", "Mark VI Triangle",
        "Mark I Classic", "Mark L Nano", "Orbital Rings", "Minimal Pulse"
    };

    public static final String[] BG_MODES = {
        "PERSPECTIVE_GRID", "HEX_MATRIX", "CARBON_GRID", "RADAR_SWEEP",
        "CIRCUIT_BOARD", "STARFIELD", "SOLID_VOID", "WALLPAPER"
    };
    public static final String[] BG_LABELS = {
        "3D Horizon Grid", "Hex Matrix", "Carbon Grid", "Radar Sweep",
        "Circuit Board", "Starfield", "Solid Void", "Live Wallpaper"
    };

    public static final String[] HOME_LAYOUTS = {
        "ARC_RADIAL", "HOLO_LIST", "TWIN_COLUMN", "CYBER_GRID", "MINIMAL_HUD"
    };
    public static final String[] HOME_LAYOUT_LABELS = {
        "Arc Radial Dock", "Holographic List", "Twin Columns", "Cyber Grid", "Minimal HUD"
    };

    public static final String[] DRAWER_LAYOUTS = { "GRID", "LIST", "CATEGORIES" };
    public static final String[] DRAWER_LAYOUT_LABELS = { "Grid", "List", "Category Tabs" };

    public static final String[] ICON_SHAPES = { "HEXAGON", "CIRCLE", "SQUIRCLE", "DIAMOND", "SQUARE" };
    public static final String[] ICON_SHAPE_LABELS = { "Hexagon", "Circle", "Squircle", "Diamond", "Square" };

    public static final String[] ICON_STYLES = { "HUD_TINTED", "FULL_COLOR", "OUTLINE_GLOW", "TEXT_ONLY" };
    public static final String[] ICON_STYLE_LABELS = { "HUD Tinted", "Full Color", "Neon Outline", "Text Only" };

    public static final String[] FONT_STYLES = { "MONO", "TECH_SANS", "CONDENSED" };
    public static final String[] FONT_LABELS = { "Monospace", "Tech Sans", "Condensed" };

    public static final String[] AI_LEVELS = { "BASIC", "TACTICAL", "GENIUS", "OMNI_AI" };
    public static final String[] AI_LEVEL_LABELS = { "LVL-1 Basic", "LVL-2 Tactical", "LVL-3 Genius", "LVL-4 Omni AI" };

    public static final String[] GESTURE_ACTIONS = {
        "NONE", "DRAWER", "CONSOLE", "TORCH", "NOTIFICATIONS", "SETTINGS", "CAMERA", "CUSTOMIZE", "VOICE", "NEXT_THEME"
    };
    public static final String[] GESTURE_ACTION_LABELS = {
        "None", "App Drawer", "Command Console", "Toggle Torch", "Notifications",
        "System Settings", "Camera", "Customization", "Voice Command", "Cycle Theme"
    };

    public static final String[] STYLE_PRESETS = {
        "ENDGAME_COMMAND", "TACTICAL_HUD", "QUANTUM_CYBER", "STARK_GOLD", "MINIMAL_STEALTH", "DAILY_DRIVER"
    };
    public static final String[] STYLE_PRESET_LABELS = {
        "Endgame Command", "Tactical HUD", "Quantum Cyber", "Stark Gold", "Minimal Stealth", "Daily Driver"
    };

    private final SharedPreferences sp;

    public LauncherPrefs(Context context) {
        this.sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ---- Theme & Multi-Accent Colors ----
    public String getThemeId() { return sp.getString("theme_id", "ENDGAME_NANO"); }
    public void setThemeId(String v) { sp.edit().putString("theme_id", v).apply(); }

    public boolean isUseCustomColors() { return sp.getBoolean("use_custom_colors", false); }
    public void setUseCustomColors(boolean v) { sp.edit().putBoolean("use_custom_colors", v).apply(); }

    public String getCustomPrimaryHex() { return sp.getString("custom_primary_hex", "#00F0FF"); }
    public void setCustomPrimaryHex(String v) { sp.edit().putString("custom_primary_hex", v).apply(); }

    public String getCustomSecondaryHex() { return sp.getString("custom_secondary_hex", "#3A7BFF"); }
    public void setCustomSecondaryHex(String v) { sp.edit().putString("custom_secondary_hex", v).apply(); }

    public String getCustomAccentHex() { return sp.getString("custom_accent_hex", "#FFB703"); }
    public void setCustomAccentHex(String v) { sp.edit().putString("custom_accent_hex", v).apply(); }

    public String getCustomBgHex() { return sp.getString("custom_bg_hex", "#02060D"); }
    public void setCustomBgHex(String v) { sp.edit().putString("custom_bg_hex", v).apply(); }

    public int getBgOpacity() { return sp.getInt("bg_opacity", 94); }
    public void setBgOpacity(int v) { sp.edit().putInt("bg_opacity", clamp(v, 0, 100)).apply(); }

    public int getSurfaceOpacity() { return sp.getInt("surface_opacity", 78); }
    public void setSurfaceOpacity(int v) { sp.edit().putInt("surface_opacity", clamp(v, 10, 100)).apply(); }

    public int getPrimaryColor() {
        ThemePreset p = ThemePreset.byId(getThemeId());
        return isUseCustomColors() ? ThemePreset.parseHexSafe(getCustomPrimaryHex(), p.primary) : p.primary;
    }

    public int getSecondaryColor() {
        ThemePreset p = ThemePreset.byId(getThemeId());
        return isUseCustomColors() ? ThemePreset.parseHexSafe(getCustomSecondaryHex(), p.secondary) : p.secondary;
    }

    public int getAccentColor() {
        ThemePreset p = ThemePreset.byId(getThemeId());
        return isUseCustomColors() ? ThemePreset.parseHexSafe(getCustomAccentHex(), p.accent) : p.accent;
    }

    public int getGlowColor() {
        ThemePreset p = ThemePreset.byId(getThemeId());
        return isUseCustomColors() ? ThemePreset.blend(getPrimaryColor(), 0xFFFFFFFF, 0.35f) : p.glow;
    }

    public int getBaseBgColor() {
        ThemePreset p = ThemePreset.byId(getThemeId());
        return isUseCustomColors() ? ThemePreset.parseHexSafe(getCustomBgHex(), p.background) : p.background;
    }

    public int getBgColorWithOpacity() {
        int opacity = "WALLPAPER".equals(getBgMode()) ? Math.min(getBgOpacity(), 42) : getBgOpacity();
        return ThemePreset.withAlphaFloat(getBaseBgColor(), opacity / 100f);
    }

    public int getSurfaceColor() {
        ThemePreset p = ThemePreset.byId(getThemeId());
        return ThemePreset.withAlphaFloat(p.surface, getSurfaceOpacity() / 100f);
    }

    public int getTextColor() { return ThemePreset.byId(getThemeId()).text; }
    public int getMutedColor() { return ThemePreset.byId(getThemeId()).muted; }
    public int getAlertColor() { return ThemePreset.byId(getThemeId()).alert; }
    public int getSuccessColor() { return ThemePreset.byId(getThemeId()).success; }

    public void cycleTheme() {
        ThemePreset[] all = ThemePreset.PRESETS;
        String cur = getThemeId();
        int idx = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i].id.equals(cur)) { idx = i; break; }
        }
        setUseCustomColors(false);
        setThemeId(all[(idx + 1) % all.length].id);
    }

    // ---- AI Intelligence & Voice ----
    public String getAiLevel() { return sp.getString("ai_level", "OMNI_AI"); }
    public void setAiLevel(String v) { sp.edit().putString("ai_level", v).apply(); }

    public int getAiRank() {
        String lvl = getAiLevel();
        for (int i = 0; i < AI_LEVELS.length; i++) {
            if (AI_LEVELS[i].equals(lvl)) return i + 1;
        }
        return 4;
    }

    public String getAiShortLabel() {
        int r = getAiRank();
        if (r == 1) return "IQ:L1";
        if (r == 2) return "IQ:L2";
        if (r == 3) return "IQ:L3";
        return "IQ:OMNI";
    }

    public boolean isTtsEnabled() { return sp.getBoolean("tts_enabled", true); }
    public void setTtsEnabled(boolean v) { sp.edit().putBoolean("tts_enabled", v).apply(); }

    public int getTtsPitch() { return sp.getInt("tts_pitch", 92); } // 60..140
    public void setTtsPitch(int v) { sp.edit().putInt("tts_pitch", clamp(v, 60, 140)).apply(); }

    public int getTtsRate() { return sp.getInt("tts_rate", 104); } // 60..150
    public void setTtsRate(int v) { sp.edit().putInt("tts_rate", clamp(v, 60, 150)).apply(); }

    public boolean isShowIntelBanner() { return sp.getBoolean("show_intel_banner", true); }
    public void setShowIntelBanner(boolean v) { sp.edit().putBoolean("show_intel_banner", v).apply(); }

    // ---- Arc Reactor ----
    public boolean isShowReactor() { return sp.getBoolean("show_reactor", true); }
    public void setShowReactor(boolean v) { sp.edit().putBoolean("show_reactor", v).apply(); }

    public String getReactorStyle() { return sp.getString("reactor_style", "STARK_HELMET"); }
    public void setReactorStyle(String v) { sp.edit().putString("reactor_style", v).apply(); }

    public int getReactorSize() { return sp.getInt("reactor_size", 104); }
    public void setReactorSize(int v) { sp.edit().putInt("reactor_size", clamp(v, 60, 140)).apply(); }

    public int getReactorSpeed() { return sp.getInt("reactor_speed", 115); }
    public void setReactorSpeed(int v) { sp.edit().putInt("reactor_speed", clamp(v, 0, 300)).apply(); }

    public int getReactorGlow() { return sp.getInt("reactor_glow", 115); }
    public void setReactorGlow(int v) { sp.edit().putInt("reactor_glow", clamp(v, 20, 160)).apply(); }

    public String getReactorTapAction() { return sp.getString("reactor_tap_action", "CONSOLE"); }
    public void setReactorTapAction(String v) { sp.edit().putString("reactor_tap_action", v).apply(); }

    public String getReactorLongAction() { return sp.getString("reactor_long_action", "VOICE"); }
    public void setReactorLongAction(String v) { sp.edit().putString("reactor_long_action", v).apply(); }

    // ---- Background & Advanced HUD FX ----
    public String getBgMode() { return sp.getString("bg_mode", "PERSPECTIVE_GRID"); }
    public void setBgMode(String v) { sp.edit().putString("bg_mode", v).apply(); }

    public int getGridOpacity() { return sp.getInt("grid_opacity", 40); }
    public void setGridOpacity(int v) { sp.edit().putInt("grid_opacity", clamp(v, 0, 100)).apply(); }

    public boolean isScanlines() { return sp.getBoolean("scanlines", true); }
    public void setScanlines(boolean v) { sp.edit().putBoolean("scanlines", v).apply(); }

    public boolean isParticles() { return sp.getBoolean("particles", true); }
    public void setParticles(boolean v) { sp.edit().putBoolean("particles", v).apply(); }

    public boolean isCornerBrackets() { return sp.getBoolean("corner_brackets", true); }
    public void setCornerBrackets(boolean v) { sp.edit().putBoolean("corner_brackets", v).apply(); }

    public boolean isVignette() { return sp.getBoolean("vignette", true); }
    public void setVignette(boolean v) { sp.edit().putBoolean("vignette", v).apply(); }

    public boolean isRadarOverlay() { return sp.getBoolean("radar_overlay", true); }
    public void setRadarOverlay(boolean v) { sp.edit().putBoolean("radar_overlay", v).apply(); }

    public boolean isShowHudCoords() { return sp.getBoolean("show_hud_coords", true); }
    public void setShowHudCoords(boolean v) { sp.edit().putBoolean("show_hud_coords", v).apply(); }

    public boolean isShowWaveform() { return sp.getBoolean("show_waveform", true); }
    public void setShowWaveform(boolean v) { sp.edit().putBoolean("show_waveform", v).apply(); }

    public boolean isShowFlankDials() { return sp.getBoolean("show_flank_dials", true); }
    public void setShowFlankDials(boolean v) { sp.edit().putBoolean("show_flank_dials", v).apply(); }

    // ---- Clock, Greeting & Telemetry ----
    public boolean isShowClock() { return sp.getBoolean("show_clock", true); }
    public void setShowClock(boolean v) { sp.edit().putBoolean("show_clock", v).apply(); }

    public boolean is24Hour() { return sp.getBoolean("is_24_hour", true); }
    public void set24Hour(boolean v) { sp.edit().putBoolean("is_24_hour", v).apply(); }

    public boolean isShowSeconds() { return sp.getBoolean("show_seconds", true); }
    public void setShowSeconds(boolean v) { sp.edit().putBoolean("show_seconds", v).apply(); }

    public boolean isShowDate() { return sp.getBoolean("show_date", true); }
    public void setShowDate(boolean v) { sp.edit().putBoolean("show_date", v).apply(); }

    public int getClockScale() { return sp.getInt("clock_scale", 100); }
    public void setClockScale(int v) { sp.edit().putInt("clock_scale", clamp(v, 70, 145)).apply(); }

    public String getCallsign() { return sp.getString("callsign", "SIR"); }
    public void setCallsign(String v) { sp.edit().putString("callsign", v == null ? "SIR" : v.trim()).apply(); }

    public String getOsLabel() { return sp.getString("os_label", "J.A.R.V.I.S. // MK-85 OS"); }
    public void setOsLabel(String v) { sp.edit().putString("os_label", v == null ? "J.A.R.V.I.S." : v.trim()).apply(); }

    public boolean isShowGreeting() { return sp.getBoolean("show_greeting", true); }
    public void setShowGreeting(boolean v) { sp.edit().putBoolean("show_greeting", v).apply(); }

    public boolean isShowTelemetry() { return sp.getBoolean("show_telemetry", true); }
    public void setShowTelemetry(boolean v) { sp.edit().putBoolean("show_telemetry", v).apply(); }

    public boolean isShowQuickControls() { return sp.getBoolean("show_quick_controls", true); }
    public void setShowQuickControls(boolean v) { sp.edit().putBoolean("show_quick_controls", v).apply(); }

    public boolean isShowHomeSearch() { return sp.getBoolean("show_home_search", true); }
    public void setShowHomeSearch(boolean v) { sp.edit().putBoolean("show_home_search", v).apply(); }

    // ---- Layout & Icons ----
    public String getHomeLayout() { return sp.getString("home_layout", "ARC_RADIAL"); }
    public void setHomeLayout(String v) { sp.edit().putString("home_layout", v).apply(); }

    public String getDrawerLayout() { return sp.getString("drawer_layout", "GRID"); }
    public void setDrawerLayout(String v) { sp.edit().putString("drawer_layout", v).apply(); }

    public int getDrawerColumns() { return sp.getInt("drawer_columns", 4); }
    public void setDrawerColumns(int v) { sp.edit().putInt("drawer_columns", clamp(v, 3, 6)).apply(); }

    public int getDockColumns() { return sp.getInt("dock_columns", 4); }
    public void setDockColumns(int v) { sp.edit().putInt("dock_columns", clamp(v, 3, 6)).apply(); }

    public String getIconShape() { return sp.getString("icon_shape", "HEXAGON"); }
    public void setIconShape(String v) { sp.edit().putString("icon_shape", v).apply(); }

    public String getIconStyle() { return sp.getString("icon_style", "HUD_TINTED"); }
    public void setIconStyle(String v) { sp.edit().putString("icon_style", v).apply(); }

    public int getIconSizeDp() { return sp.getInt("icon_size_dp", 44); }
    public void setIconSizeDp(int v) { sp.edit().putInt("icon_size_dp", clamp(v, 32, 66)).apply(); }

    public int getLabelSizeSp() { return sp.getInt("label_size_sp", 10); }
    public void setLabelSizeSp(int v) { sp.edit().putInt("label_size_sp", clamp(v, 9, 16)).apply(); }

    public boolean isUppercaseLabels() { return sp.getBoolean("uppercase_labels", true); }
    public void setUppercaseLabels(boolean v) { sp.edit().putBoolean("uppercase_labels", v).apply(); }

    public boolean isShowAppLabels() { return sp.getBoolean("show_app_labels", true); }
    public void setShowAppLabels(boolean v) { sp.edit().putBoolean("show_app_labels", v).apply(); }

    public boolean isShowDockBg() { return sp.getBoolean("show_dock_bg", true); }
    public void setShowDockBg(boolean v) { sp.edit().putBoolean("show_dock_bg", v).apply(); }

    public String getFontStyle() { return sp.getString("font_style", "MONO"); }
    public void setFontStyle(String v) { sp.edit().putString("font_style", v).apply(); }

    public Typeface getTypeface(boolean bold) {
        String style = getFontStyle();
        int tfStyle = bold ? Typeface.BOLD : Typeface.NORMAL;
        if ("TECH_SANS".equals(style)) return Typeface.create("sans-serif", tfStyle);
        if ("CONDENSED".equals(style)) return Typeface.create("sans-serif-condensed", tfStyle);
        return Typeface.create(Typeface.MONOSPACE, tfStyle);
    }

    // ---- Gestures ----
    public String getGestureSwipeUp() { return sp.getString("g_swipe_up", "DRAWER"); }
    public void setGestureSwipeUp(String v) { sp.edit().putString("g_swipe_up", v).apply(); }

    public String getGestureSwipeDown() { return sp.getString("g_swipe_down", "NOTIFICATIONS"); }
    public void setGestureSwipeDown(String v) { sp.edit().putString("g_swipe_down", v).apply(); }

    public String getGestureSwipeLeft() { return sp.getString("g_swipe_left", "CONSOLE"); }
    public void setGestureSwipeLeft(String v) { sp.edit().putString("g_swipe_left", v).apply(); }

    public String getGestureSwipeRight() { return sp.getString("g_swipe_right", "CUSTOMIZE"); }
    public void setGestureSwipeRight(String v) { sp.edit().putString("g_swipe_right", v).apply(); }

    public String getGestureDoubleTap() { return sp.getString("g_double_tap", "TORCH"); }
    public void setGestureDoubleTap(String v) { sp.edit().putString("g_double_tap", v).apply(); }

    public String getGestureLongPress() { return sp.getString("g_long_press", "CUSTOMIZE"); }
    public void setGestureLongPress(String v) { sp.edit().putString("g_long_press", v).apply(); }

    // ---- Experience ----
    public boolean isHaptics() { return sp.getBoolean("haptics", true); }
    public void setHaptics(boolean v) { sp.edit().putBoolean("haptics", v).apply(); }

    public boolean isSfxEnabled() { return sp.getBoolean("sfx_enabled", true); }
    public void setSfxEnabled(boolean v) { sp.edit().putBoolean("sfx_enabled", v).apply(); }

    public int getAnimSpeed() { return sp.getInt("anim_speed", 110); }
    public void setAnimSpeed(int v) { sp.edit().putInt("anim_speed", clamp(v, 0, 200)).apply(); }

    public boolean isFullscreen() { return sp.getBoolean("fullscreen", false); }
    public void setFullscreen(boolean v) { sp.edit().putBoolean("fullscreen", v).apply(); }

    public boolean isBootSequence() { return sp.getBoolean("boot_sequence", true); }
    public void setBootSequence(boolean v) { sp.edit().putBoolean("boot_sequence", v).apply(); }

    public boolean isShowHiddenApps() { return sp.getBoolean("show_hidden_apps", false); }
    public void setShowHiddenApps(boolean v) { sp.edit().putBoolean("show_hidden_apps", v).apply(); }

    // ---- J.A.R.V.I.S. Persistent Memory / Notes Vault ----
    public List<String> getNotes() { return getStringList("jarvis_notes_json"); }
    public void addNote(String note) {
        if (note == null || note.trim().isEmpty()) return;
        List<String> list = getNotes();
        list.add(note.trim());
        saveStringList("jarvis_notes_json", list);
    }
    public boolean removeNote(int oneBasedIndex) {
        List<String> list = getNotes();
        int idx = oneBasedIndex - 1;
        if (idx < 0 || idx >= list.size()) return false;
        list.remove(idx);
        saveStringList("jarvis_notes_json", list);
        return true;
    }
    public void clearNotes() { saveStringList("jarvis_notes_json", new ArrayList<>()); }

    // ---- App Customization ----
    public List<String> getFavorites() { return getStringList("favorites_json"); }
    public void setFavorites(List<String> list) { saveStringList("favorites_json", list); }
    public boolean isFavorite(String pkg) { return getFavorites().contains(pkg); }
    public void toggleFavorite(String pkg) {
        List<String> list = getFavorites();
        if (list.contains(pkg)) list.remove(pkg);
        else list.add(pkg);
        setFavorites(list);
    }

    public Set<String> getHiddenApps() { return new HashSet<>(sp.getStringSet("hidden_apps", Collections.emptySet())); }
    public void toggleHidden(String pkg) {
        Set<String> set = getHiddenApps();
        if (set.contains(pkg)) set.remove(pkg);
        else set.add(pkg);
        sp.edit().putStringSet("hidden_apps", set).apply();
    }

    public Map<String, String> getCustomLabels() { return getStringMap("custom_labels_json"); }
    public void setCustomLabel(String pkg, String label) {
        Map<String, String> map = getCustomLabels();
        if (label == null || label.trim().isEmpty()) map.remove(pkg);
        else map.put(pkg, label.trim());
        saveStringMap("custom_labels_json", map);
    }

    public Map<String, String> getCustomCategories() { return getStringMap("custom_categories_json"); }
    public void setCustomCategory(String pkg, String category) {
        Map<String, String> map = getCustomCategories();
        if (category == null || category.trim().isEmpty()) map.remove(pkg);
        else map.put(pkg, category.trim().toUpperCase());
        saveStringMap("custom_categories_json", map);
    }

    public List<String> getRecents() { return getStringList("recents_json"); }
    public void pushRecent(String pkg) {
        if (pkg == null) return;
        List<String> rec = getRecents();
        rec.remove(pkg);
        rec.add(0, pkg);
        while (rec.size() > 12) rec.remove(rec.size() - 1);
        saveStringList("recents_json", rec);
    }

    public void recordPinnedInitialized() { sp.edit().putBoolean("pinned_init_done", true).apply(); }
    public boolean isPinnedInitialized() { return sp.getBoolean("pinned_init_done", false); }

    // ---- One-Tap Style Presets ----
    public void applyStylePreset(String presetId) {
        setUseCustomColors(false);
        if ("ENDGAME_COMMAND".equals(presetId)) {
            setThemeId("ENDGAME_NANO");
            setReactorStyle("STARK_HELMET");
            setBgMode("PERSPECTIVE_GRID");
            setBgOpacity(94);
            setGridOpacity(42);
            setScanlines(true);
            setParticles(true);
            setCornerBrackets(true);
            setRadarOverlay(true);
            setShowHudCoords(true);
            setShowWaveform(true);
            setShowFlankDials(true);
            setShowIntelBanner(true);
            setVignette(true);
            setHomeLayout("ARC_RADIAL");
            setIconShape("HEXAGON");
            setIconStyle("HUD_TINTED");
            setAiLevel("OMNI_AI");
            setFontStyle("MONO");
            setUppercaseLabels(true);
        } else if ("QUANTUM_CYBER".equals(presetId)) {
            setThemeId("NEON_HYPER");
            setReactorStyle("QUANTUM_LATTICE");
            setBgMode("HEX_MATRIX");
            setBgOpacity(92);
            setGridOpacity(48);
            setScanlines(true);
            setParticles(true);
            setCornerBrackets(true);
            setRadarOverlay(true);
            setShowHudCoords(true);
            setShowWaveform(true);
            setShowFlankDials(true);
            setShowIntelBanner(true);
            setHomeLayout("TWIN_COLUMN");
            setIconShape("DIAMOND");
            setIconStyle("OUTLINE_GLOW");
            setAiLevel("OMNI_AI");
            setFontStyle("MONO");
            setUppercaseLabels(true);
        } else if ("TACTICAL_HUD".equals(presetId)) {
            setThemeId("MARK_VII");
            setReactorStyle("MARK_VII");
            setBgMode("CARBON_GRID");
            setBgOpacity(94);
            setGridOpacity(36);
            setScanlines(true);
            setParticles(true);
            setCornerBrackets(true);
            setRadarOverlay(true);
            setShowHudCoords(true);
            setShowWaveform(true);
            setShowFlankDials(true);
            setShowIntelBanner(true);
            setHomeLayout("HOLO_LIST");
            setIconShape("HEXAGON");
            setIconStyle("HUD_TINTED");
            setAiLevel("GENIUS");
            setFontStyle("MONO");
            setUppercaseLabels(true);
        } else if ("STARK_GOLD".equals(presetId)) {
            setThemeId("MARK_LXXXV");
            setReactorStyle("MARK_VI_TRI");
            setBgMode("HEX_MATRIX");
            setBgOpacity(93);
            setGridOpacity(44);
            setScanlines(true);
            setParticles(true);
            setCornerBrackets(true);
            setRadarOverlay(true);
            setShowHudCoords(true);
            setShowWaveform(true);
            setShowFlankDials(true);
            setShowIntelBanner(true);
            setHomeLayout("CYBER_GRID");
            setIconShape("DIAMOND");
            setIconStyle("OUTLINE_GLOW");
            setAiLevel("OMNI_AI");
            setFontStyle("CONDENSED");
            setUppercaseLabels(true);
        } else if ("MINIMAL_STEALTH".equals(presetId)) {
            setThemeId("STEALTH_EMERALD");
            setReactorStyle("MINIMAL_PULSE");
            setBgMode("SOLID_VOID");
            setBgOpacity(98);
            setGridOpacity(12);
            setScanlines(false);
            setParticles(false);
            setCornerBrackets(false);
            setRadarOverlay(false);
            setShowHudCoords(false);
            setShowWaveform(false);
            setShowFlankDials(false);
            setShowIntelBanner(false);
            setHomeLayout("MINIMAL_HUD");
            setIconShape("CIRCLE");
            setIconStyle("TEXT_ONLY");
            setShowTelemetry(false);
            setShowQuickControls(false);
            setFontStyle("MONO");
            setUppercaseLabels(true);
        } else if ("DAILY_DRIVER".equals(presetId)) {
            setThemeId("ARC_ICE");
            setReactorStyle("MARK_L_NANO");
            setBgMode("WALLPAPER");
            setBgOpacity(38);
            setGridOpacity(22);
            setScanlines(false);
            setParticles(true);
            setCornerBrackets(true);
            setRadarOverlay(false);
            setShowHudCoords(false);
            setShowWaveform(true);
            setShowFlankDials(false);
            setShowIntelBanner(true);
            setHomeLayout("CYBER_GRID");
            setIconShape("SQUIRCLE");
            setIconStyle("FULL_COLOR");
            setShowTelemetry(true);
            setShowQuickControls(true);
            setFontStyle("TECH_SANS");
            setUppercaseLabels(false);
        }
    }

    // ---- Export / Import JSON Config Backup ----
    public String exportJson() {
        try {
            JSONObject obj = new JSONObject();
            Map<String, ?> all = sp.getAll();
            for (Map.Entry<String, ?> entry : all.entrySet()) {
                String k = entry.getKey();
                if ("recents_json".equals(k)) continue;
                Object val = entry.getValue();
                if (val instanceof Set<?>) {
                    JSONArray arr = new JSONArray();
                    for (Object s : (Set<?>) val) arr.put(String.valueOf(s));
                    obj.put(k, arr);
                } else obj.put(k, val);
            }
            return obj.toString(2);
        } catch (Exception e) {
            return "{}";
        }
    }

    public boolean importJson(String json) {
        try {
            JSONObject obj = new JSONObject(json);
            SharedPreferences.Editor ed = sp.edit();
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                Object v = obj.get(k);
                if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                else if (v instanceof Integer) ed.putInt(k, (Integer) v);
                else if (v instanceof Number) ed.putInt(k, ((Number) v).intValue());
                else if (v instanceof JSONArray) {
                    JSONArray arr = (JSONArray) v;
                    Set<String> set = new HashSet<>();
                    for (int i = 0; i < arr.length(); i++) set.add(arr.optString(i));
                    ed.putStringSet(k, set);
                } else if (v instanceof String) ed.putString(k, (String) v);
            }
            ed.apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void resetAll() { sp.edit().clear().apply(); }

    private List<String> getStringList(String key) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString(key, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i);
                if (s != null && !s.isEmpty() && !out.contains(s)) out.add(s);
            }
        } catch (Exception ignored) {}
        return out;
    }

    private void saveStringList(String key, List<String> list) {
        JSONArray arr = new JSONArray();
        for (String s : list) arr.put(s);
        sp.edit().putString(key, arr.toString()).apply();
    }

    private Map<String, String> getStringMap(String key) {
        Map<String, String> map = new HashMap<>();
        try {
            JSONObject obj = new JSONObject(sp.getString(key, "{}"));
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                map.put(k, obj.optString(k));
            }
        } catch (Exception ignored) {}
        return map;
    }

    private void saveStringMap(String key, Map<String, String> map) {
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, String> e : map.entrySet()) obj.put(e.getKey(), e.getValue());
        } catch (Exception ignored) {}
        sp.edit().putString(key, obj.toString()).apply();
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
