package com.jarvis.launcher.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.jarvis.launcher.JarvisApp;
import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;
import com.jarvis.launcher.data.AppEntry;
import com.jarvis.launcher.fx.HudFrameDrawable;

import java.util.List;

public class CustomizationSheet extends LinearLayout {
    public interface Host {
        void onClose();
        void onChanged();
    }

    private static final String[] TABS = { "PRESETS", "THEME", "REACTOR", "HUD FX", "LAYOUT", "ICONS", "AI/VOICE", "INPUT" };

    private final JarvisApp app;
    private final LauncherPrefs prefs;
    private final Host host;
    private final LinearLayout tabStrip;
    private final LinearLayout content;
    private int currentTab = 0;

    public CustomizationSheet(Context ctx, JarvisApp app, Host host) {
        super(ctx);
        this.app = app;
        this.prefs = app.prefs;
        this.host = host;

        setOrientation(LinearLayout.VERTICAL);
        setClickable(true);
        setBackgroundColor(ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.80f));
        setPadding(UiUtils.dp(ctx, 12), UiUtils.dp(ctx, 18), UiUtils.dp(ctx, 12), UiUtils.dp(ctx, 12));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiUtils.label(ctx, prefs, "// STARK HUD STUDIO v2.0", 13f, prefs.getPrimaryColor(), true);
        title.setLetterSpacing(0.10f);
        top.addView(title, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(UiUtils.hudButton(ctx, prefs, "DONE", true, v -> {
            app.sound.playConfirm();
            host.onClose();
        }));
        addView(top);

        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        tabStrip = new LinearLayout(ctx);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(tabStrip);
        LayoutParams tslp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tslp.topMargin = UiUtils.dp(ctx, 10);
        tslp.bottomMargin = UiUtils.dp(ctx, 8);
        addView(hsv, tslp);

        ScrollView sv = new ScrollView(ctx);
        sv.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, UiUtils.dp(ctx, 24));
        sv.addView(content);
        addView(sv, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        renderTabs();
        renderCurrentTab();
    }

    public void openTab(int idx) {
        currentTab = Math.max(0, Math.min(TABS.length - 1, idx));
        renderTabs();
        renderCurrentTab();
    }

    private void renderTabs() {
        tabStrip.removeAllViews();
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView chip = UiUtils.chip(getContext(), prefs, TABS[i], i == currentTab, v -> {
                app.sound.haptic(v, false);
                app.sound.playTick();
                currentTab = idx;
                renderTabs();
                renderCurrentTab();
            });
            LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiUtils.dp(getContext(), 6);
            tabStrip.addView(chip, lp);
        }
    }

    private void notifyLive() {
        setBackgroundColor(ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.80f));
        host.onChanged();
    }

    private void renderCurrentTab() {
        content.removeAllViews();
        switch (currentTab) {
            case 0: buildPresetsTab(); break;
            case 1: buildThemeTab(); break;
            case 2: buildReactorTab(); break;
            case 3: buildHudFxTab(); break;
            case 4: buildLayoutTab(); break;
            case 5: buildIconsTab(); break;
            case 6: buildAiVoiceTab(); break;
            case 7: buildInputTab(); break;
        }
    }

    private void buildPresetsTab() {
        Context ctx = getContext();
        LinearLayout card = UiUtils.sectionCard(ctx, prefs, "One-Tap Full HUD Presets");
        for (int i = 0; i < LauncherPrefs.STYLE_PRESETS.length; i++) {
            final String id = LauncherPrefs.STYLE_PRESETS[i];
            final String name = LauncherPrefs.STYLE_PRESET_LABELS[i];
            TextView btn = UiUtils.hudButton(ctx, prefs, "APPLY // " + name.toUpperCase(), i == 0, v -> {
                app.sound.haptic(v, true);
                app.sound.playBoot();
                prefs.applyStylePreset(id);
                notifyLive();
                renderTabs();
                renderCurrentTab();
                Toast.makeText(ctx, name + " activated", Toast.LENGTH_SHORT).show();
            });
            LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = UiUtils.dp(ctx, 6);
            card.addView(btn, lp);
        }
        content.addView(card);

        LinearLayout sysCard = UiUtils.sectionCard(ctx, prefs, "System & Backup");
        LayoutParams dlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.bottomMargin = UiUtils.dp(ctx, 6);
        sysCard.addView(UiUtils.hudButton(ctx, prefs, "SET AS DEFAULT PHONE LAUNCHER", true, v -> {
            try {
                Intent intent = new Intent(Settings.ACTION_HOME_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(ctx, "Open Settings → Apps → Default apps → Home app", Toast.LENGTH_LONG).show();
            }
        }), dlp);
        sysCard.addView(UiUtils.hudButton(ctx, prefs, "EXPORT CONFIG (COPY JSON BACKUP)", false, v -> {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("JARVIS Config", prefs.exportJson()));
            Toast.makeText(ctx, "Config JSON copied!", Toast.LENGTH_SHORT).show();
        }), dlp);
        sysCard.addView(UiUtils.hudButton(ctx, prefs, "IMPORT CONFIG (PASTE JSON)", false, v -> promptImportJson()), dlp);
        sysCard.addView(UiUtils.hudButton(ctx, prefs, "FACTORY RESET ALL SETTINGS", false, v -> {
            new AlertDialog.Builder(ctx)
                .setTitle("Reset J.A.R.V.I.S. OS?")
                .setMessage("This restores all themes, AI settings, layouts, and gestures to defaults.")
                .setPositiveButton("Reset", (d, w) -> {
                    prefs.resetAll();
                    app.apps.syncFlags();
                    notifyLive();
                    renderTabs();
                    renderCurrentTab();
                })
                .setNegativeButton("Cancel", null)
                .show();
        }));
        content.addView(sysCard);
    }

    private void buildThemeTab() {
        Context ctx = getContext();
        LinearLayout palCard = UiUtils.sectionCard(ctx, prefs, "10 Multi-Accent Stark Palettes");
        String activeId = prefs.getThemeId();
        boolean useCustom = prefs.isUseCustomColors();

        for (int i = 0; i < ThemePreset.PRESETS.length; i += 2) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LayoutParams rlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = UiUtils.dp(ctx, 6);
            row.setLayoutParams(rlp);

            for (int j = 0; j < 2 && i + j < ThemePreset.PRESETS.length; j++) {
                final ThemePreset tp = ThemePreset.PRESETS[i + j];
                boolean sel = !useCustom && tp.id.equals(activeId);
                LinearLayout tile = new LinearLayout(ctx);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setPadding(UiUtils.dp(ctx, 8), UiUtils.dp(ctx, 8), UiUtils.dp(ctx, 8), UiUtils.dp(ctx, 8));
                tile.setBackground(new HudFrameDrawable(
                    sel ? ThemePreset.withAlphaFloat(tp.primary, 0.24f) : ThemePreset.withAlphaFloat(tp.background, 0.88f),
                    sel ? tp.primary : ThemePreset.withAlphaFloat(tp.primary, 0.45f),
                    tp.accent, UiUtils.dp(ctx, sel ? 1.5f : 1f), UiUtils.dp(ctx, 5), sel
                ));
                // Tri-color plasma swatch bar
                LinearLayout dots = new LinearLayout(ctx);
                dots.setOrientation(LinearLayout.HORIZONTAL);
                for (int c : new int[]{tp.primary, tp.secondary, tp.accent}) {
                    View sw = new View(ctx);
                    GradientDrawable sgd = new GradientDrawable();
                    sgd.setCornerRadius(UiUtils.dp(ctx, 2));
                    sgd.setColor(c);
                    sw.setBackground(sgd);
                    LayoutParams slp = new LayoutParams(0, UiUtils.dp(ctx, 6), 1f);
                    slp.rightMargin = UiUtils.dp(ctx, 3);
                    dots.addView(sw, slp);
                }
                tile.addView(dots);

                TextView nm = UiUtils.label(ctx, prefs, tp.name, 10.5f, sel ? Color.WHITE : tp.text, sel);
                nm.setPadding(0, UiUtils.dp(ctx, 5), 0, 0);
                tile.addView(nm);
                tile.addView(UiUtils.label(ctx, prefs, tp.code, 8.8f, tp.accent, false));

                tile.setOnClickListener(v -> {
                    app.sound.playTick();
                    prefs.setUseCustomColors(false);
                    prefs.setThemeId(tp.id);
                    notifyLive();
                    renderTabs();
                    renderCurrentTab();
                });

                LayoutParams tlp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (j == 0) tlp.rightMargin = UiUtils.dp(ctx, 6);
                row.addView(tile, tlp);
            }
            palCard.addView(row);
        }
        content.addView(palCard);

        LinearLayout customCard = UiUtils.sectionCard(ctx, prefs, "Custom Tri-Color HEX Override");
        customCard.addView(UiUtils.toggleRow(ctx, prefs, "Use Custom HEX Colors", prefs.isUseCustomColors(), v -> {
            prefs.setUseCustomColors(v); notifyLive(); renderCurrentTab();
        }));
        LayoutParams hlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = UiUtils.dp(ctx, 6);
        customCard.addView(UiUtils.hudButton(ctx, prefs, "PRIMARY: " + prefs.getCustomPrimaryHex(), false,
            v -> promptHex("Primary HEX", prefs.getCustomPrimaryHex(), hex -> { prefs.setUseCustomColors(true); prefs.setCustomPrimaryHex(hex); notifyLive(); renderTabs(); renderCurrentTab(); })), hlp);
        customCard.addView(UiUtils.hudButton(ctx, prefs, "SECONDARY: " + prefs.getCustomSecondaryHex(), false,
            v -> promptHex("Secondary HEX", prefs.getCustomSecondaryHex(), hex -> { prefs.setUseCustomColors(true); prefs.setCustomSecondaryHex(hex); notifyLive(); renderCurrentTab(); })), hlp);
        customCard.addView(UiUtils.hudButton(ctx, prefs, "ACCENT HIGHLIGHT: " + prefs.getCustomAccentHex(), false,
            v -> promptHex("Accent HEX", prefs.getCustomAccentHex(), hex -> { prefs.setUseCustomColors(true); prefs.setCustomAccentHex(hex); notifyLive(); renderCurrentTab(); })), hlp);
        customCard.addView(UiUtils.hudButton(ctx, prefs, "BACKDROP: " + prefs.getCustomBgHex(), false,
            v -> promptHex("Backdrop HEX", prefs.getCustomBgHex(), hex -> { prefs.setUseCustomColors(true); prefs.setCustomBgHex(hex); notifyLive(); renderCurrentTab(); })));
        content.addView(customCard);

        LinearLayout opCard = UiUtils.sectionCard(ctx, prefs, "Transparency & Wallpaper Blend");
        opCard.addView(UiUtils.sliderRow(ctx, prefs, "Backdrop Opacity (0 = Wallpaper)", 0, 100, prefs.getBgOpacity(), "%", v -> { prefs.setBgOpacity(v); notifyLive(); }));
        opCard.addView(UiUtils.sliderRow(ctx, prefs, "HUD Card Opacity", 15, 100, prefs.getSurfaceOpacity(), "%", v -> { prefs.setSurfaceOpacity(v); notifyLive(); }));
        content.addView(opCard);
    }

    private void buildReactorTab() {
        Context ctx = getContext();
        LinearLayout card = UiUtils.sectionCard(ctx, prefs, "Arc Reactor Core (8 Architectures)");
        card.addView(UiUtils.toggleRow(ctx, prefs, "Show Arc Reactor", prefs.isShowReactor(), v -> { prefs.setShowReactor(v); notifyLive(); }));
        addOptionGrid(card, "Design Style", LauncherPrefs.REACTOR_STYLES, LauncherPrefs.REACTOR_LABELS,
            prefs.getReactorStyle(), val -> { prefs.setReactorStyle(val); notifyLive(); renderCurrentTab(); });
        card.addView(UiUtils.sliderRow(ctx, prefs, "Core Size", 60, 140, prefs.getReactorSize(), "%", v -> { prefs.setReactorSize(v); notifyLive(); }));
        card.addView(UiUtils.sliderRow(ctx, prefs, "Rotation Speed", 0, 300, prefs.getReactorSpeed(), "%", v -> { prefs.setReactorSpeed(v); notifyLive(); }));
        card.addView(UiUtils.sliderRow(ctx, prefs, "Glow Intensity", 20, 160, prefs.getReactorGlow(), "%", v -> { prefs.setReactorGlow(v); notifyLive(); }));
        content.addView(card);

        LinearLayout actCard = UiUtils.sectionCard(ctx, prefs, "Reactor Touch Actions");
        actCard.addView(actionRow("Tap Arc Reactor", prefs.getReactorTapAction(), a -> { prefs.setReactorTapAction(a); renderCurrentTab(); }));
        actCard.addView(actionRow("Long-Press Arc Reactor", prefs.getReactorLongAction(), a -> { prefs.setReactorLongAction(a); renderCurrentTab(); }));
        content.addView(actCard);
    }

    private void buildHudFxTab() {
        Context ctx = getContext();
        LinearLayout bgCard = UiUtils.sectionCard(ctx, prefs, "Holographic Backdrop Engine");
        addOptionGrid(bgCard, "Mode", LauncherPrefs.BG_MODES, LauncherPrefs.BG_LABELS,
            prefs.getBgMode(), val -> { prefs.setBgMode(val); notifyLive(); renderCurrentTab(); });
        bgCard.addView(UiUtils.sliderRow(ctx, prefs, "Pattern Grid Intensity", 0, 100, prefs.getGridOpacity(), "%", v -> { prefs.setGridOpacity(v); notifyLive(); }));
        content.addView(bgCard);

        LinearLayout fxCard = UiUtils.sectionCard(ctx, prefs, "Advanced Helmet HUD Overlays");
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Live Neural Waveform Strip", prefs.isShowWaveform(), v -> { prefs.setShowWaveform(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Circular Diagnostic Dials (PWR/MEM/STO)", prefs.isShowFlankDials(), v -> { prefs.setShowFlankDials(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Floating Coords & Pitch Ladders", prefs.isShowHudCoords(), v -> { prefs.setShowHudCoords(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Scanlines & Dual Sweep Bar", prefs.isScanlines(), v -> { prefs.setScanlines(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Neural Constellation Particles", prefs.isParticles(), v -> { prefs.setParticles(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "HUD Corner Framing Brackets", prefs.isCornerBrackets(), v -> { prefs.setCornerBrackets(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Dual-Color Radar Sweep Rings", prefs.isRadarOverlay(), v -> { prefs.setRadarOverlay(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Chromatic Radial Vignette", prefs.isVignette(), v -> { prefs.setVignette(v); notifyLive(); }));
        fxCard.addView(UiUtils.toggleRow(ctx, prefs, "Boot-Up Sequence on Start", prefs.isBootSequence(), prefs::setBootSequence));
        content.addView(fxCard);
    }

    private void buildLayoutTab() {
        Context ctx = getContext();
        LinearLayout homeCard = UiUtils.sectionCard(ctx, prefs, "Home Screen Architecture");
        addOptionGrid(homeCard, "Layout Mode", LauncherPrefs.HOME_LAYOUTS, LauncherPrefs.HOME_LAYOUT_LABELS,
            prefs.getHomeLayout(), val -> { prefs.setHomeLayout(val); notifyLive(); renderCurrentTab(); });
        homeCard.addView(UiUtils.sliderRow(ctx, prefs, "Dock Columns", 3, 6, prefs.getDockColumns(), " cols", v -> { prefs.setDockColumns(v); notifyLive(); }));
        homeCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Proactive AI Intel Banner", prefs.isShowIntelBanner(), v -> { prefs.setShowIntelBanner(v); notifyLive(); }));
        homeCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Dock HUD Plate", prefs.isShowDockBg(), v -> { prefs.setShowDockBg(v); notifyLive(); }));
        homeCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Search/Command Bar", prefs.isShowHomeSearch(), v -> { prefs.setShowHomeSearch(v); notifyLive(); }));
        homeCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Quick Hardware Bar", prefs.isShowQuickControls(), v -> { prefs.setShowQuickControls(v); notifyLive(); }));
        homeCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Compact Telemetry Strip", prefs.isShowTelemetry(), v -> { prefs.setShowTelemetry(v); notifyLive(); }));
        content.addView(homeCard);

        LinearLayout clkCard = UiUtils.sectionCard(ctx, prefs, "Clock & Identity");
        clkCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Clock", prefs.isShowClock(), v -> { prefs.setShowClock(v); notifyLive(); }));
        clkCard.addView(UiUtils.toggleRow(ctx, prefs, "24-Hour Format", prefs.is24Hour(), v -> { prefs.set24Hour(v); notifyLive(); }));
        clkCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Seconds", prefs.isShowSeconds(), v -> { prefs.setShowSeconds(v); notifyLive(); }));
        clkCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Date", prefs.isShowDate(), v -> { prefs.setShowDate(v); notifyLive(); }));
        clkCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Greeting", prefs.isShowGreeting(), v -> { prefs.setShowGreeting(v); notifyLive(); }));
        clkCard.addView(UiUtils.sliderRow(ctx, prefs, "Clock Scale", 70, 145, prefs.getClockScale(), "%", v -> { prefs.setClockScale(v); notifyLive(); }));

        LayoutParams blp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = UiUtils.dp(ctx, 6);
        blp.bottomMargin = UiUtils.dp(ctx, 6);
        clkCard.addView(UiUtils.hudButton(ctx, prefs, "CALLSIGN: " + prefs.getCallsign() + "  [EDIT]", false,
            v -> promptText("Your Callsign (e.g. SIR, TONY, ONKAR)", prefs.getCallsign(), val -> { prefs.setCallsign(val); notifyLive(); renderCurrentTab(); })), blp);
        clkCard.addView(UiUtils.hudButton(ctx, prefs, "OS LABEL: " + prefs.getOsLabel() + "  [EDIT]", false,
            v -> promptText("Custom OS Header", prefs.getOsLabel(), val -> { prefs.setOsLabel(val); notifyLive(); renderCurrentTab(); })));
        content.addView(clkCard);
    }

    private void buildIconsTab() {
        Context ctx = getContext();
        LinearLayout shapeCard = UiUtils.sectionCard(ctx, prefs, "Icon Engine & Masking");
        addOptionGrid(shapeCard, "Icon Frame Shape", LauncherPrefs.ICON_SHAPES, LauncherPrefs.ICON_SHAPE_LABELS,
            prefs.getIconShape(), val -> { prefs.setIconShape(val); notifyLive(); renderCurrentTab(); });
        addOptionGrid(shapeCard, "Icon Render Style", LauncherPrefs.ICON_STYLES, LauncherPrefs.ICON_STYLE_LABELS,
            prefs.getIconStyle(), val -> { prefs.setIconStyle(val); notifyLive(); renderCurrentTab(); });
        shapeCard.addView(UiUtils.sliderRow(ctx, prefs, "Icon Size", 32, 66, prefs.getIconSizeDp(), " dp", v -> { prefs.setIconSizeDp(v); notifyLive(); }));
        shapeCard.addView(UiUtils.sliderRow(ctx, prefs, "Label Font Size", 9, 16, prefs.getLabelSizeSp(), " sp", v -> { prefs.setLabelSizeSp(v); notifyLive(); }));
        shapeCard.addView(UiUtils.toggleRow(ctx, prefs, "Show App Labels", prefs.isShowAppLabels(), v -> { prefs.setShowAppLabels(v); notifyLive(); }));
        shapeCard.addView(UiUtils.toggleRow(ctx, prefs, "Uppercase Labels", prefs.isUppercaseLabels(), v -> { prefs.setUppercaseLabels(v); notifyLive(); }));
        content.addView(shapeCard);

        LinearLayout drwCard = UiUtils.sectionCard(ctx, prefs, "App Drawer & Typography");
        addOptionGrid(drwCard, "Drawer Layout", LauncherPrefs.DRAWER_LAYOUTS, LauncherPrefs.DRAWER_LAYOUT_LABELS,
            prefs.getDrawerLayout(), val -> { prefs.setDrawerLayout(val); notifyLive(); renderCurrentTab(); });
        drwCard.addView(UiUtils.sliderRow(ctx, prefs, "Drawer Columns", 3, 6, prefs.getDrawerColumns(), " cols", v -> { prefs.setDrawerColumns(v); notifyLive(); }));
        addOptionGrid(drwCard, "HUD Font Style", LauncherPrefs.FONT_STYLES, LauncherPrefs.FONT_LABELS,
            prefs.getFontStyle(), val -> { prefs.setFontStyle(val); notifyLive(); renderTabs(); renderCurrentTab(); });
        drwCard.addView(UiUtils.toggleRow(ctx, prefs, "Show Hidden Apps in Drawer", prefs.isShowHiddenApps(), prefs::setShowHiddenApps));
        content.addView(drwCard);
    }

    private void buildAiVoiceTab() {
        Context ctx = getContext();
        LinearLayout aiCard = UiUtils.sectionCard(ctx, prefs, "J.A.R.V.I.S. Understanding Level");
        addOptionGrid(aiCard, "Intelligence Tier", LauncherPrefs.AI_LEVELS, LauncherPrefs.AI_LEVEL_LABELS,
            prefs.getAiLevel(), val -> {
                prefs.setAiLevel(val);
                notifyLive();
                renderCurrentTab();
                app.voice.speak("Intelligence tier switched to " + prefs.getAiShortLabel().replace("IQ:", ""));
            });
        String desc;
        int r = prefs.getAiRank();
        if (r == 1) desc = "LVL-1 BASIC: Exact commands & app launching.";
        else if (r == 2) desc = "LVL-2 TACTICAL: Fuzzy spell-correction, natural torch/theme commands & smart diagnostics.";
        else if (r == 3) desc = "LVL-3 GENIUS: Adds natural math/GST/units, Memory Vault notes, timers, alarms & self-customization.";
        else desc = "LVL-4 OMNI AI (MAX): Full persona reasoning, proactive health alerts, multi-turn follow-ups ('open it', '+ 18%') & spoken UK voice.";
        TextView dtv = UiUtils.label(ctx, prefs, desc, 10.5f, prefs.getAccentColor(), false);
        dtv.setPadding(0, UiUtils.dp(ctx, 4), 0, 0);
        aiCard.addView(dtv);
        content.addView(aiCard);

        LinearLayout vCard = UiUtils.sectionCard(ctx, prefs, "Voice Synthesis (Android TTS)");
        vCard.addView(UiUtils.toggleRow(ctx, prefs, "Speak J.A.R.V.I.S. Replies Aloud", prefs.isTtsEnabled(), prefs::setTtsEnabled));
        vCard.addView(UiUtils.sliderRow(ctx, prefs, "Voice Pitch", 60, 140, prefs.getTtsPitch(), "%", prefs::setTtsPitch));
        vCard.addView(UiUtils.sliderRow(ctx, prefs, "Speech Speed", 60, 150, prefs.getTtsRate(), "%", prefs::setTtsRate));
        vCard.addView(UiUtils.hudButton(ctx, prefs, "TEST VOICE RESPONSE", true, v ->
            app.voice.speak("All systems online and calibrated at Omni intelligence, " + prefs.getCallsign() + ".")));
        content.addView(vCard);

        LinearLayout nCard = UiUtils.sectionCard(ctx, prefs, "Memory Vault Notes (" + prefs.getNotes().size() + ")");
        nCard.addView(UiUtils.hudButton(ctx, prefs, "CLEAR ALL SAVED NOTES", false, v -> {
            prefs.clearNotes();
            notifyLive();
            renderCurrentTab();
            Toast.makeText(ctx, "Memory vault cleared", Toast.LENGTH_SHORT).show();
        }));
        content.addView(nCard);
    }

    private void buildInputTab() {
        Context ctx = getContext();
        LinearLayout gCard = UiUtils.sectionCard(ctx, prefs, "Home Screen Gestures");
        gCard.addView(actionRow("Swipe Up", prefs.getGestureSwipeUp(), a -> { prefs.setGestureSwipeUp(a); renderCurrentTab(); }));
        gCard.addView(actionRow("Swipe Down", prefs.getGestureSwipeDown(), a -> { prefs.setGestureSwipeDown(a); renderCurrentTab(); }));
        gCard.addView(actionRow("Swipe Left", prefs.getGestureSwipeLeft(), a -> { prefs.setGestureSwipeLeft(a); renderCurrentTab(); }));
        gCard.addView(actionRow("Swipe Right", prefs.getGestureSwipeRight(), a -> { prefs.setGestureSwipeRight(a); renderCurrentTab(); }));
        gCard.addView(actionRow("Double Tap", prefs.getGestureDoubleTap(), a -> { prefs.setGestureDoubleTap(a); renderCurrentTab(); }));
        gCard.addView(actionRow("Long Press", prefs.getGestureLongPress(), a -> { prefs.setGestureLongPress(a); renderCurrentTab(); }));
        content.addView(gCard);

        LinearLayout perfCard = UiUtils.sectionCard(ctx, prefs, "Audio, Haptics & Performance");
        perfCard.addView(UiUtils.toggleRow(ctx, prefs, "Haptic Pulse Feedback", prefs.isHaptics(), prefs::setHaptics));
        perfCard.addView(UiUtils.toggleRow(ctx, prefs, "Futuristic SFX Beeps", prefs.isSfxEnabled(), v -> {
            prefs.setSfxEnabled(v);
            if (v) app.sound.playConfirm();
        }));
        perfCard.addView(UiUtils.sliderRow(ctx, prefs, "Animation Speed (0 = Off)", 0, 200, prefs.getAnimSpeed(), "%", v -> { prefs.setAnimSpeed(v); notifyLive(); }));
        perfCard.addView(UiUtils.toggleRow(ctx, prefs, "Fullscreen Immersive Mode", prefs.isFullscreen(), v -> { prefs.setFullscreen(v); notifyLive(); }));
        content.addView(perfCard);
    }

    private void addOptionGrid(LinearLayout parent, String label, String[] ids, String[] labels, String current, TextCallback cb) {
        Context ctx = getContext();
        TextView hdr = UiUtils.label(ctx, prefs, label, 11.2f, prefs.getMutedColor(), false);
        LayoutParams hlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = UiUtils.dp(ctx, 4);
        hlp.bottomMargin = UiUtils.dp(ctx, 5);
        parent.addView(hdr, hlp);

        for (int i = 0; i < ids.length; i += 2) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LayoutParams rlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = UiUtils.dp(ctx, 5);
            row.setLayoutParams(rlp);
            for (int j = 0; j < 2 && i + j < ids.length; j++) {
                final String id = ids[i + j];
                final String lbl = labels[i + j];
                TextView c = UiUtils.chip(ctx, prefs, lbl, id.equals(current), v -> {
                    app.sound.playTick();
                    cb.onText(id);
                });
                LayoutParams clp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (j == 0 && i + 1 < ids.length) clp.rightMargin = UiUtils.dp(ctx, 6);
                row.addView(c, clp);
            }
            parent.addView(row);
        }
    }

    private View actionRow(final String label, String currentAction, final TextCallback cb) {
        Context ctx = getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiUtils.dp(ctx, 6), 0, UiUtils.dp(ctx, 6));
        row.addView(UiUtils.label(ctx, prefs, label, 12f, prefs.getTextColor(), false),
            new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(UiUtils.chip(ctx, prefs, formatAction(currentAction), !"NONE".equals(currentAction), v -> pickAction(label, cb)));
        row.setOnClickListener(v -> pickAction(label, cb));
        return row;
    }

    private String formatAction(String code) {
        if (code == null) return "None";
        if (code.startsWith("APP:")) {
            AppEntry e = app.apps.findByPackage(code.substring(4));
            return e != null ? e.displayLabel : "App";
        }
        for (int i = 0; i < LauncherPrefs.GESTURE_ACTIONS.length; i++) {
            if (LauncherPrefs.GESTURE_ACTIONS[i].equals(code)) return LauncherPrefs.GESTURE_ACTION_LABELS[i];
        }
        return code;
    }

    private void pickAction(String title, final TextCallback cb) {
        String[] labels = new String[LauncherPrefs.GESTURE_ACTION_LABELS.length + 1];
        System.arraycopy(LauncherPrefs.GESTURE_ACTION_LABELS, 0, labels, 0, LauncherPrefs.GESTURE_ACTION_LABELS.length);
        labels[labels.length - 1] = "Launch Specific App...";
        new AlertDialog.Builder(getContext())
            .setTitle(title + " Action")
            .setItems(labels, (d, which) -> {
                if (which < LauncherPrefs.GESTURE_ACTIONS.length) cb.onText(LauncherPrefs.GESTURE_ACTIONS[which]);
                else pickAppForAction(title, cb);
            }).show();
    }

    private void pickAppForAction(String title, final TextCallback cb) {
        final List<AppEntry> list = app.apps.getVisibleApps(false);
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) names[i] = list.get(i).displayLabel;
        new AlertDialog.Builder(getContext())
            .setTitle("Pick App for " + title)
            .setItems(names, (d, which) -> cb.onText("APP:" + list.get(which).packageName)).show();
    }

    private void promptText(String title, String initial, final TextCallback cb) {
        final EditText et = new EditText(getContext());
        et.setText(initial);
        new AlertDialog.Builder(getContext()).setTitle(title).setView(et)
            .setPositiveButton("Apply", (d, w) -> cb.onText(et.getText().toString()))
            .setNegativeButton("Cancel", null).show();
    }

    private void promptHex(String title, String initial, final TextCallback cb) {
        final EditText et = new EditText(getContext());
        et.setText(initial);
        et.setHint("#00F0FF");
        et.setInputType(InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        new AlertDialog.Builder(getContext()).setTitle(title)
            .setMessage("Enter 6-digit hex color (e.g. #00F0FF, #FFB703, #F15BB5)")
            .setView(et)
            .setPositiveButton("Apply", (d, w) -> {
                String s = et.getText().toString().trim();
                if (!s.startsWith("#")) s = "#" + s;
                cb.onText(s.toUpperCase());
            }).setNegativeButton("Cancel", null).show();
    }

    private void promptImportJson() {
        final EditText et = new EditText(getContext());
        et.setHint("Paste exported J.A.R.V.I.S. JSON here...");
        et.setMinLines(4);
        new AlertDialog.Builder(getContext()).setTitle("Import Config Backup").setView(et)
            .setPositiveButton("Import", (d, w) -> {
                boolean ok = prefs.importJson(et.getText().toString());
                Toast.makeText(getContext(), ok ? "Config restored!" : "Invalid JSON", Toast.LENGTH_SHORT).show();
                if (ok) { app.apps.syncFlags(); notifyLive(); renderTabs(); renderCurrentTab(); }
            }).setNegativeButton("Cancel", null).show();
    }

    private interface TextCallback { void onText(String val); }
}
