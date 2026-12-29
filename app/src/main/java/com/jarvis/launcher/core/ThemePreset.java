package com.jarvis.launcher.core;

import android.graphics.Color;

public class ThemePreset {
    public final String id;
    public final String name;
    public final String code;
    public final int primary;
    public final int secondary;
    public final int accent;
    public final int glow;
    public final int background;
    public final int surface;
    public final int text;
    public final int muted;
    public final int alert;
    public final int success;

    public ThemePreset(
            String id, String name, String code,
            int primary, int secondary, int accent, int glow,
            int background, int surface,
            int text, int muted, int alert, int success) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.primary = primary;
        this.secondary = secondary;
        this.accent = accent;
        this.glow = glow;
        this.background = background;
        this.surface = surface;
        this.text = text;
        this.muted = muted;
        this.alert = alert;
        this.success = success;
    }

    public static final ThemePreset[] PRESETS = new ThemePreset[] {
        new ThemePreset(
            "ENDGAME_NANO", "Endgame Holo", "MK-85H",
            0xFF00F0FF, 0xFF3A7BFF, 0xFFFFB703, 0xFF66FFFF,
            0xFF02060D, 0xCC071526,
            0xFFEAFBFF, 0xFF70A9C7, 0xFFFF3864, 0xFF00FFA3
        ),
        new ThemePreset(
            "MARK_VII", "Mark VII Cyan", "MK-07",
            0xFF00E5FF, 0xFF0077FF, 0xFFFF8F00, 0xFF7DF9FF,
            0xFF02070F, 0xCC061424,
            0xFFE6FAFF, 0xFF69A8BF, 0xFFFF4F5E, 0xFF00E676
        ),
        new ThemePreset(
            "NEON_HYPER", "Quantum Prism", "QT-99",
            0xFF00F5D4, 0xFF9B5DE5, 0xFFF15BB5, 0xFF00BBF9,
            0xFF05020F, 0xCC120A26,
            0xFFF3F0FF, 0xFF9B8AC4, 0xFFFF3366, 0xFF00F5D4
        ),
        new ThemePreset(
            "MARK_LXXXV", "Mark LXXXV Gold", "MK-85",
            0xFFFFC43D, 0xFFFF3D2E, 0xFF00E5FF, 0xFFFFE57F,
            0xFF0B0403, 0xCC1F0E08,
            0xFFFFF4DC, 0xFFC7946B, 0xFFFF2244, 0xFF5CFFB0
        ),
        new ThemePreset(
            "ARC_ICE", "Arc Reactor Ice", "ARC-01",
            0xFF8EF6FF, 0xFF4C8DFF, 0xFFC084FC, 0xFFD9FCFF,
            0xFF030A14, 0xCC0A192A,
            0xFFF2FDFF, 0xFF7FAEC8, 0xFFFF6E6E, 0xFF69F0AE
        ),
        new ThemePreset(
            "HULKBUSTER", "Hulkbuster Amber", "HB-44",
            0xFFFF9500, 0xFFFF2E00, 0xFF00F0FF, 0xFFFFC966,
            0xFF0A0502, 0xCC1B1007,
            0xFFFFF1E0, 0xFFB8875E, 0xFFFF1744, 0xFF76FF03
        ),
        new ThemePreset(
            "STEALTH_EMERALD", "Stealth Emerald", "ST-09",
            0xFF00FF9C, 0xFF00B8D4, 0xFFFFD60A, 0xFF80FFCE,
            0xFF020B07, 0xCC061B13,
            0xFFE3FFF4, 0xFF5FA88D, 0xFFFF5C7C, 0xFF00FF9C
        ),
        new ThemePreset(
            "VIBRANIUM", "Vibranium Violet", "VB-18",
            0xFFC77DFF, 0xFF5A67FF, 0xFF00F5D4, 0xFFE5B8FF,
            0xFF06030E, 0xCC140B26,
            0xFFF5ECFF, 0xFF9C84BA, 0xFFFF5CA8, 0xFF4AF2C5
        ),
        new ThemePreset(
            "ULTRON_CRIMSON", "Crimson Protocol", "CR-00",
            0xFFFF3358, 0xFFFF7A2F, 0xFF00E5FF, 0xFFFF85A1,
            0xFF0D0206, 0xCC1E070F,
            0xFFFFEBF0, 0xFFBA6C80, 0xFFFFC400, 0xFF39FFB4
        ),
        new ThemePreset(
            "STARK_SILVER", "Stark Titanium", "TI-99",
            0xFFDCEBFF, 0xFF5E8BFF, 0xFFFFB703, 0xFFFFFFFF,
            0xFF05070B, 0xCC111722,
            0xFFF4F8FC, 0xFF7E92A6, 0xFFFF5A5F, 0xFF4EE4A0
        )
    };

    public static ThemePreset byId(String id) {
        if (id != null) {
            for (ThemePreset p : PRESETS) {
                if (p.id.equals(id)) return p;
            }
        }
        return PRESETS[0];
    }

    public static int parseHexSafe(String hex, int fallback) {
        if (hex == null) return fallback;
        String clean = hex.trim();
        if (clean.isEmpty()) return fallback;
        if (!clean.startsWith("#")) clean = "#" + clean;
        try {
            return Color.parseColor(clean) | 0xFF000000;
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (color & 0x00FFFFFF) | (a << 24);
    }

    public static int withAlphaFloat(int color, float fraction) {
        return withAlpha(color, Math.round(Math.max(0f, Math.min(1f, fraction)) * 255f));
    }

    public static int blend(int c1, int c2, float ratio) {
        float r = Math.max(0f, Math.min(1f, ratio));
        float ir = 1f - r;
        int a = Math.round(Color.alpha(c1) * ir + Color.alpha(c2) * r);
        int red = Math.round(Color.red(c1) * ir + Color.red(c2) * r);
        int green = Math.round(Color.green(c1) * ir + Color.green(c2) * r);
        int blue = Math.round(Color.blue(c1) * ir + Color.blue(c2) * r);
        return Color.argb(a, red, green, blue);
    }
}
