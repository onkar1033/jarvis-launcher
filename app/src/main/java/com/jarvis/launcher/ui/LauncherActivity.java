package com.jarvis.launcher.ui;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.jarvis.launcher.JarvisApp;
import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.SystemActions;
import com.jarvis.launcher.core.TelemetryHelper;
import com.jarvis.launcher.core.ThemePreset;
import com.jarvis.launcher.data.AppEntry;
import com.jarvis.launcher.fx.ArcReactorView;
import com.jarvis.launcher.fx.HudBackgroundView;
import com.jarvis.launcher.fx.HudFrameDrawable;
import com.jarvis.launcher.fx.HudIconView;
import com.jarvis.launcher.fx.HudTelemetryDialView;
import com.jarvis.launcher.fx.NeuralWaveformView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LauncherActivity extends Activity {
    private static final int REQ_VOICE = 707;

    private JarvisApp app;
    private LauncherPrefs prefs;

    private FrameLayout root;
    private HudBackgroundView bgView;
    private LinearLayout homeLayer;
    private FrameLayout overlayLayer;
    private ArcReactorView reactorView;
    private NeuralWaveformView homeWaveform;
    private HudTelemetryDialView dialPwr, dialMem, dialSto;

    private TextView clockTv, dateTv, greetTv, intelTv;
    private TextView telemetryBatTv, telemetryRamTv, telemetryStoTv, telemetryNetTv;
    private TextView torchBtn, audioBtn;

    private GestureDetector gestureDetector;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean tickerRunning = false;
    private boolean bootPlayed = false;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateClockAndTelemetry();
            if (tickerRunning) {
                handler.postDelayed(this, prefs.isShowSeconds() ? 1000L : 5000L);
            }
        }
    };

    private final BroadcastReceiver pkgReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (app != null && app.apps != null) {
                app.apps.reload();
                rebuildHome();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = (JarvisApp) getApplication();
        prefs = app.prefs;

        configureWindow();

        root = new FrameLayout(this);
        bgView = new HudBackgroundView(this, prefs);
        root.addView(bgView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        homeLayer = new LinearLayout(this);
        homeLayer.setOrientation(LinearLayout.VERTICAL);
        root.addView(homeLayer, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        overlayLayer = new FrameLayout(this);
        root.addView(overlayLayer, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        applyInsetsPadding();

        setupGestures();
        app.apps.reload();
        rebuildHome();

        IntentFilter pf = new IntentFilter();
        pf.addAction(Intent.ACTION_PACKAGE_ADDED);
        pf.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pf.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pf.addDataScheme("package");
        try { registerReceiver(pkgReceiver, pf); } catch (Exception ignored) {}

        if (prefs.isBootSequence() && !bootPlayed) {
            bootPlayed = true;
            showBootSequence();
        }
    }

    private void configureWindow() {
        Window w = getWindow();
        if (w != null) {
            w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
        }
        applyFullscreenFlag();
    }

    private void applyFullscreenFlag() {
        Window w = getWindow();
        if (w == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                if (prefs.isFullscreen()) {
                    c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                } else {
                    c.show(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                }
            }
        }
    }

    private void applyInsetsPadding() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                homeLayer.setPadding(UiUtils.dp(this, 14), Math.max(sys.top, UiUtils.dp(this, 10)),
                    UiUtils.dp(this, 14), Math.max(sys.bottom, UiUtils.dp(this, 10)));
                overlayLayer.setPadding(0, Math.max(0, sys.top - UiUtils.dp(this, 8)), 0, Math.max(0, sys.bottom - UiUtils.dp(this, 6)));
                return insets;
            });
        } else {
            homeLayer.setPadding(UiUtils.dp(this, 14), UiUtils.dp(this, 28), UiUtils.dp(this, 14), UiUtils.dp(this, 18));
        }
    }

    private void setupGestures() {
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_THRESHOLD = 95;
            private static final int SWIPE_VELOCITY = 120;
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onDoubleTap(MotionEvent e) {
                if (overlayLayer.getChildCount() == 0) {
                    app.sound.haptic(root, false);
                    executeAction(prefs.getGestureDoubleTap());
                    return true;
                }
                return false;
            }
            @Override public void onLongPress(MotionEvent e) {
                if (overlayLayer.getChildCount() == 0) {
                    app.sound.haptic(root, true);
                    executeAction(prefs.getGestureLongPress());
                }
            }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (overlayLayer.getChildCount() > 0 || e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX(), dy = e2.getY() - e1.getY();
                if (Math.abs(dy) > Math.abs(dx)) {
                    if (Math.abs(dy) > SWIPE_THRESHOLD && Math.abs(vy) > SWIPE_VELOCITY) {
                        app.sound.playTick();
                        executeAction(dy < 0 ? prefs.getGestureSwipeUp() : prefs.getGestureSwipeDown());
                        return true;
                    }
                } else {
                    if (Math.abs(dx) > SWIPE_THRESHOLD && Math.abs(vx) > SWIPE_VELOCITY) {
                        app.sound.playTick();
                        executeAction(dx < 0 ? prefs.getGestureSwipeLeft() : prefs.getGestureSwipeRight());
                        return true;
                    }
                }
                return false;
            }
        });
        homeLayer.setOnTouchListener((v, event) -> gestureDetector.onTouchEvent(event));
    }

    private void executeAction(String action) {
        if (action == null || "NONE".equals(action)) return;
        if (homeWaveform != null) homeWaveform.pulse();
        if (action.startsWith("APP:")) {
            app.sound.playOpen();
            app.apps.launchPackage(action.substring(4));
            return;
        }
        switch (action) {
            case "DRAWER": openDrawer(); break;
            case "CONSOLE": openConsole(); break;
            case "CUSTOMIZE": openCustomize(0); break;
            case "TORCH":
                SystemActions.toggleTorch(this);
                app.sound.playConfirm();
                updateQuickButtons();
                break;
            case "NOTIFICATIONS": SystemActions.expandNotifications(this); break;
            case "SETTINGS": SystemActions.openSettings(this, Settings.ACTION_SETTINGS); break;
            case "CAMERA": SystemActions.openCamera(this); break;
            case "VOICE": SystemActions.startVoiceInput(this, REQ_VOICE); break;
            case "NEXT_THEME":
                prefs.cycleTheme();
                app.sound.playOpen();
                rebuildHome();
                Toast.makeText(this, "Theme: " + ThemePreset.byId(prefs.getThemeId()).name, Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void rebuildHome() {
        applyFullscreenFlag();
        bgView.invalidate();
        homeLayer.removeAllViews();

        int primary = prefs.getPrimaryColor();
        int accent = prefs.getAccentColor();
        int muted = prefs.getMutedColor();

        // 1. Top Helmet Status Rail (OS + IQ Tier + Theme + Studio)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView osTv = UiUtils.label(this, prefs, "◉ " + prefs.getOsLabel(), 9.6f, primary, true);
        osTv.setLetterSpacing(0.10f);
        osTv.setSingleLine(true);
        topBar.addView(osTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView iqChip = UiUtils.chip(this, prefs, prefs.getAiShortLabel(), false, v -> {
            app.sound.playTick();
            openCustomize(6); // open AI/VOICE tab directly!
        });
        iqChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f);
        iqChip.setTextColor(accent);
        iqChip.setPadding(UiUtils.dp(this, 6), UiUtils.dp(this, 3), UiUtils.dp(this, 6), UiUtils.dp(this, 3));
        LinearLayout.LayoutParams iqlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iqlp.rightMargin = UiUtils.dp(this, 4);
        topBar.addView(iqChip, iqlp);

        TextView themeTag = UiUtils.chip(this, prefs, ThemePreset.byId(prefs.getThemeId()).code, false, v -> executeAction("NEXT_THEME"));
        themeTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f);
        themeTag.setPadding(UiUtils.dp(this, 6), UiUtils.dp(this, 3), UiUtils.dp(this, 6), UiUtils.dp(this, 3));
        LinearLayout.LayoutParams ttlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ttlp.rightMargin = UiUtils.dp(this, 4);
        topBar.addView(themeTag, ttlp);

        TextView customBtn = UiUtils.chip(this, prefs, "⚙ HUD", true, v -> {
            app.sound.haptic(v, false);
            app.sound.playTick();
            openCustomize(0);
        });
        customBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.2f);
        customBtn.setPadding(UiUtils.dp(this, 7), UiUtils.dp(this, 3), UiUtils.dp(this, 7), UiUtils.dp(this, 3));
        topBar.addView(customBtn);
        homeLayer.addView(topBar);

        // 2. Proactive Intelligence Feed Banner
        if (prefs.isShowIntelBanner()) {
            intelTv = UiUtils.label(this, prefs, "SYNCING NEURAL CORE...", 8.8f, accent, true);
            intelTv.setLetterSpacing(0.08f);
            intelTv.setSingleLine(true);
            intelTv.setPadding(UiUtils.dp(this, 9), UiUtils.dp(this, 4), UiUtils.dp(this, 9), UiUtils.dp(this, 4));
            intelTv.setBackground(new HudFrameDrawable(
                ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.62f),
                ThemePreset.withAlphaFloat(primary, 0.45f), accent,
                UiUtils.dp(this, 1), UiUtils.dp(this, 5), true
            ));
            intelTv.setOnClickListener(v -> {
                app.sound.playOpen();
                openConsole();
            });
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ilp.topMargin = UiUtils.dp(this, 5);
            homeLayer.addView(intelTv, ilp);
        } else {
            intelTv = null;
        }

        // 3. Clock + Greeting + Date
        if (prefs.isShowClock() || prefs.isShowDate() || prefs.isShowGreeting()) {
            LinearLayout clockBox = new LinearLayout(this);
            clockBox.setOrientation(LinearLayout.VERTICAL);
            clockBox.setGravity(Gravity.CENTER_HORIZONTAL);
            clockBox.setPadding(0, UiUtils.dp(this, 5), 0, UiUtils.dp(this, 2));

            if (prefs.isShowGreeting()) {
                greetTv = UiUtils.label(this, prefs, "INITIALIZING", 9.5f, muted, true);
                greetTv.setLetterSpacing(0.18f);
                greetTv.setGravity(Gravity.CENTER);
                clockBox.addView(greetTv);
            } else greetTv = null;

            if (prefs.isShowClock()) {
                clockTv = UiUtils.label(this, prefs, "00:00", 34f * (prefs.getClockScale() / 100f), Color.WHITE, true);
                clockTv.setGravity(Gravity.CENTER);
                clockTv.setShadowLayer(18f, 0f, 0f, ThemePreset.withAlphaFloat(primary, 0.80f));
                clockBox.addView(clockTv);
            } else clockTv = null;

            if (prefs.isShowDate()) {
                dateTv = UiUtils.label(this, prefs, "MONDAY // 01 JAN", 9.8f, primary, false);
                dateTv.setLetterSpacing(0.14f);
                dateTv.setGravity(Gravity.CENTER);
                clockBox.addView(dateTv);
            } else dateTv = null;

            homeLayer.addView(clockBox);
        } else {
            clockTv = dateTv = greetTv = null;
        }

        // 4. Circular Diagnostic Dials (PWR / MEM / STO)
        if (prefs.isShowFlankDials()) {
            LinearLayout dialRow = new LinearLayout(this);
            dialRow.setOrientation(LinearLayout.HORIZONTAL);
            dialRow.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiUtils.dp(this, 68));
            dlp.topMargin = UiUtils.dp(this, 4);

            dialPwr = new HudTelemetryDialView(this, prefs, "PWR");
            dialMem = new HudTelemetryDialView(this, prefs, "MEM");
            dialSto = new HudTelemetryDialView(this, prefs, "STO");
            dialRow.addView(dialPwr, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            dialRow.addView(dialMem, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            dialRow.addView(dialSto, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            homeLayer.addView(dialRow, dlp);
            telemetryBatTv = telemetryRamTv = telemetryStoTv = telemetryNetTv = null;
        } else if (prefs.isShowTelemetry()) {
            dialPwr = dialMem = dialSto = null;
            LinearLayout tele = new LinearLayout(this);
            tele.setOrientation(LinearLayout.HORIZONTAL);
            tele.setBackground(new HudFrameDrawable(
                ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.56f),
                ThemePreset.withAlphaFloat(primary, 0.45f), accent,
                UiUtils.dp(this, 1), UiUtils.dp(this, 6), true
            ));
            tele.setPadding(UiUtils.dp(this, 10), UiUtils.dp(this, 6), UiUtils.dp(this, 10), UiUtils.dp(this, 6));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = UiUtils.dp(this, 4);
            homeLayer.addView(tele, tlp);

            telemetryBatTv = addTeleCell(tele, "PWR", "--%");
            telemetryRamTv = addTeleCell(tele, "MEM", "--%");
            telemetryStoTv = addTeleCell(tele, "STO", "--G");
            telemetryNetTv = addTeleCell(tele, "NET", "---");
        } else {
            dialPwr = dialMem = dialSto = null;
            telemetryBatTv = telemetryRamTv = telemetryStoTv = telemetryNetTv = null;
        }

        // 5. Center Dynamic Home Layout
        FrameLayout centerArea = new FrameLayout(this);
        LinearLayout.LayoutParams centerLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        centerLp.topMargin = UiUtils.dp(this, 4);
        centerLp.bottomMargin = UiUtils.dp(this, 4);
        homeLayer.addView(centerArea, centerLp);

        String layout = prefs.getHomeLayout();
        List<AppEntry> favs = app.apps.getFavoriteApps();
        if ("HOLO_LIST".equals(layout)) buildHoloListLayout(centerArea, favs);
        else if ("TWIN_COLUMN".equals(layout)) buildTwinColumnLayout(centerArea, favs);
        else if ("CYBER_GRID".equals(layout)) buildCyberGridLayout(centerArea, favs);
        else if ("MINIMAL_HUD".equals(layout)) buildMinimalHudLayout(centerArea, favs);
        else buildArcRadialLayout(centerArea, favs);

        // 6. Live Neural Activity Waveform Strip
        if (prefs.isShowWaveform()) {
            homeWaveform = new NeuralWaveformView(this, prefs);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiUtils.dp(this, 22));
            wlp.bottomMargin = UiUtils.dp(this, 6);
            homeWaveform.setOnClickListener(v -> {
                homeWaveform.pulse();
                app.sound.playTick();
                executeAction("VOICE");
            });
            homeLayer.addView(homeWaveform, wlp);
        } else {
            homeWaveform = null;
        }

        // 7. Quick Hardware Bar
        if (prefs.isShowQuickControls()) {
            LinearLayout qBar = new LinearLayout(this);
            qBar.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            qlp.bottomMargin = UiUtils.dp(this, 6);

            torchBtn = quickPill(qBar, "TORCH", SystemActions.isTorchOn(), v -> executeAction("TORCH"));
            quickPill(qBar, "WI-FI", false, v -> SystemActions.openSettings(this, Settings.ACTION_WIFI_SETTINGS));
            audioBtn = quickPill(qBar, SystemActions.getRingerLabel(this), false, v -> {
                String mode = SystemActions.cycleRingerMode(this);
                audioBtn.setText(mode);
                app.sound.playTick();
            });
            quickPill(qBar, "CAM", false, v -> SystemActions.openCamera(this));
            quickPill(qBar, "SYS", false, v -> SystemActions.openSettings(this, Settings.ACTION_SETTINGS));
            homeLayer.addView(qBar, qlp);
        } else {
            torchBtn = audioBtn = null;
        }

        // 8. Command / AI Prompt Bar
        if (prefs.isShowHomeSearch()) {
            LinearLayout cmdBar = new LinearLayout(this);
            cmdBar.setOrientation(LinearLayout.HORIZONTAL);
            cmdBar.setGravity(Gravity.CENTER_VERTICAL);
            cmdBar.setBackground(new HudFrameDrawable(
                ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.78f),
                ThemePreset.withAlphaFloat(primary, 0.80f), accent,
                UiUtils.dp(this, 1.2f), UiUtils.dp(this, 7), true
            ));
            cmdBar.setPadding(UiUtils.dp(this, 10), UiUtils.dp(this, 8), UiUtils.dp(this, 7), UiUtils.dp(this, 8));
            cmdBar.setOnClickListener(v -> {
                app.sound.haptic(v, false);
                app.sound.playOpen();
                openConsole();
            });

            cmdBar.addView(UiUtils.label(this, prefs, ">> ", 12f, accent, true));
            TextView hint = UiUtils.label(this, prefs, "Ask J.A.R.V.I.S. (" + prefs.getAiShortLabel() + ")...", 10.8f, prefs.getMutedColor(), false);
            cmdBar.addView(hint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView mic = UiUtils.chip(this, prefs, "MIC", false, v -> {
                app.sound.playTick();
                executeAction("VOICE");
            });
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mlp.rightMargin = UiUtils.dp(this, 5);
            cmdBar.addView(mic, mlp);

            cmdBar.addView(UiUtils.chip(this, prefs, "APPS", true, v -> {
                app.sound.playOpen();
                openDrawer();
            }));
            homeLayer.addView(cmdBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        TextView hintFoot = UiUtils.label(this, prefs,
            "▲ APPS   ▼ SHADE   ◄ NEURAL AI   ► STUDIO", 8.5f,
            ThemePreset.withAlphaFloat(prefs.getMutedColor(), 0.75f), false);
        hintFoot.setGravity(Gravity.CENTER);
        hintFoot.setPadding(0, UiUtils.dp(this, 5), 0, 0);
        homeLayer.addView(hintFoot);

        updateClockAndTelemetry();
        updateQuickButtons();
    }

    private TextView addTeleCell(LinearLayout parent, String key, String val) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(UiUtils.label(this, prefs, key, 8.2f, prefs.getAccentColor(), false));
        TextView v = UiUtils.label(this, prefs, val, 11f, prefs.getPrimaryColor(), true);
        col.addView(v);
        parent.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return v;
    }

    private TextView quickPill(LinearLayout parent, String label, boolean active, View.OnClickListener onClick) {
        TextView tv = UiUtils.hudButton(this, prefs, label, active, onClick);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.2f);
        tv.setPadding(UiUtils.dp(this, 3), UiUtils.dp(this, 6), UiUtils.dp(this, 3), UiUtils.dp(this, 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = UiUtils.dp(this, 2);
        lp.rightMargin = UiUtils.dp(this, 2);
        parent.addView(tv, lp);
        return tv;
    }

    private ArcReactorView makeReactorView() {
        reactorView = new ArcReactorView(this, prefs);
        reactorView.setOnClickListener(v -> {
            app.sound.haptic(v, false);
            app.sound.playOpen();
            reactorView.triggerPulse();
            if (homeWaveform != null) homeWaveform.pulse();
            executeAction(prefs.getReactorTapAction());
        });
        reactorView.setOnLongClickListener(v -> {
            app.sound.haptic(v, true);
            reactorView.triggerPulse();
            executeAction(prefs.getReactorLongAction());
            return true;
        });
        return reactorView;
    }

    private void buildArcRadialLayout(FrameLayout container, List<AppEntry> favs) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER_HORIZONTAL);
        container.addView(wrap, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final FrameLayout arena = new FrameLayout(this);
        wrap.addView(arena, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (prefs.isShowReactor()) {
            arena.addView(makeReactorView(), new FrameLayout.LayoutParams(
                UiUtils.dp(this, 210), UiUtils.dp(this, 210), Gravity.CENTER));
        } else reactorView = null;

        final int orbitCount = Math.min(6, favs.size());
        final List<View> orbitNodes = new ArrayList<>();
        for (int i = 0; i < orbitCount; i++) {
            View node = buildCompactNode(favs.get(i));
            orbitNodes.add(node);
            arena.addView(node, new FrameLayout.LayoutParams(UiUtils.dp(this, 66), ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        arena.post(() -> {
            int w = arena.getWidth(), h = arena.getHeight();
            if (w <= 0 || h <= 0 || orbitCount == 0) return;
            float cx = w * 0.5f, cy = h * 0.5f;
            float rx = Math.min(w * 0.37f, UiUtils.dp(this, 142));
            float ry = Math.min(h * 0.38f, UiUtils.dp(this, 134));
            for (int i = 0; i < orbitCount; i++) {
                double a = Math.toRadians(-90 + (360.0 * i / orbitCount));
                View node = orbitNodes.get(i);
                node.setX(cx + (float) Math.cos(a) * rx - UiUtils.dp(this, 33));
                node.setY(cy + (float) Math.sin(a) * ry - UiUtils.dp(this, 28));
            }
        });

        int cols = prefs.getDockColumns();
        List<AppEntry> dockApps = new ArrayList<>();
        if (favs.size() > orbitCount) dockApps.addAll(favs.subList(orbitCount, Math.min(favs.size(), orbitCount + cols)));
        for (AppEntry cand : app.apps.getRecentApps(12)) {
            if (dockApps.size() >= cols) break;
            if (!containsPkg(favs, orbitCount, cand.packageName) && !containsPkg(dockApps, dockApps.size(), cand.packageName)) dockApps.add(cand);
        }
        for (AppEntry cand : app.apps.getVisibleApps(false)) {
            if (dockApps.size() >= cols) break;
            if (!containsPkg(favs, orbitCount, cand.packageName) && !containsPkg(dockApps, dockApps.size(), cand.packageName)) dockApps.add(cand);
        }
        if (!dockApps.isEmpty()) wrap.addView(buildDockRow(dockApps, cols));
    }

    private boolean containsPkg(List<AppEntry> list, int limit, String pkg) {
        for (int i = 0; i < Math.min(limit, list.size()); i++) {
            if (list.get(i).packageName.equals(pkg)) return true;
        }
        return false;
    }

    private void buildHoloListLayout(FrameLayout container, List<AppEntry> favs) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        container.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout listCol = new LinearLayout(this);
        listCol.setOrientation(LinearLayout.VERTICAL);
        listCol.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < Math.min(6, favs.size()); i++) {
            final AppEntry e = favs.get(i);
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(UiUtils.dp(this, 10), UiUtils.dp(this, 6), UiUtils.dp(this, 10), UiUtils.dp(this, 6));
            item.setBackground(new HudFrameDrawable(
                ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.58f),
                ThemePreset.withAlphaFloat(prefs.getPrimaryColor(), 0.52f), prefs.getAccentColor(),
                UiUtils.dp(this, 1), UiUtils.dp(this, 5), i == 0
            ));
            HudIconView iv = new HudIconView(this, prefs);
            iv.setApp(e);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(UiUtils.dp(this, 28), UiUtils.dp(this, 28));
            ilp.rightMargin = UiUtils.dp(this, 9);
            item.addView(iv, ilp);
            String txt = prefs.isUppercaseLabels() ? e.displayLabel.toUpperCase(Locale.US) : e.displayLabel;
            item.addView(UiUtils.label(this, prefs, txt, prefs.getLabelSizeSp() + 1f, prefs.getTextColor(), true));
            item.setOnClickListener(v -> launchEntry(v, e));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = UiUtils.dp(this, 5);
            listCol.addView(item, lp);
        }
        row.addView(listCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.35f));

        if (prefs.isShowReactor()) {
            FrameLayout rWrap = new FrameLayout(this);
            rWrap.addView(makeReactorView(), new FrameLayout.LayoutParams(UiUtils.dp(this, 145), UiUtils.dp(this, 145), Gravity.CENTER));
            row.addView(rWrap, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        } else reactorView = null;
    }

    private void buildTwinColumnLayout(FrameLayout container, List<AppEntry> favs) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        container.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL); left.setGravity(Gravity.CENTER);
        LinearLayout mid = new LinearLayout(this); mid.setOrientation(LinearLayout.VERTICAL); mid.setGravity(Gravity.CENTER);
        LinearLayout right = new LinearLayout(this); right.setOrientation(LinearLayout.VERTICAL); right.setGravity(Gravity.CENTER);

        if (prefs.isShowReactor()) mid.addView(makeReactorView(), new LinearLayout.LayoutParams(UiUtils.dp(this, 150), UiUtils.dp(this, 150)));
        else reactorView = null;

        for (int i = 0; i < Math.min(8, favs.size()); i++) {
            View node = buildCompactNode(favs.get(i));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.bottomMargin = UiUtils.dp(this, 10);
            if (i % 2 == 0) left.addView(node, nlp); else right.addView(node, nlp);
        }
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.45f));
        row.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }

    private void buildCyberGridLayout(FrameLayout container, List<AppEntry> favs) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER_HORIZONTAL);
        container.addView(wrap, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (prefs.isShowReactor()) {
            FrameLayout rBox = new FrameLayout(this);
            rBox.addView(makeReactorView(), new FrameLayout.LayoutParams(UiUtils.dp(this, 168), UiUtils.dp(this, 168), Gravity.CENTER));
            wrap.addView(rBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            reactorView = null;
            wrap.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));
        }

        int cols = prefs.getDockColumns();
        int showCount = Math.min(favs.size(), cols * 2);
        for (int i = 0; i < showCount; i += cols) {
            wrap.addView(buildDockRow(favs.subList(i, Math.min(showCount, i + cols)), cols));
        }
    }

    private void buildMinimalHudLayout(FrameLayout container, List<AppEntry> favs) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        container.addView(wrap, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (prefs.isShowReactor()) wrap.addView(makeReactorView(), new LinearLayout.LayoutParams(UiUtils.dp(this, 145), UiUtils.dp(this, 145)));
        else reactorView = null;

        for (int i = 0; i < Math.min(5, favs.size()); i++) {
            final AppEntry e = favs.get(i);
            String txt = prefs.isUppercaseLabels() ? e.displayLabel.toUpperCase(Locale.US) : e.displayLabel;
            TextView tv = UiUtils.label(this, prefs, "[ " + txt + " ]", 13.5f, prefs.getTextColor(), false);
            tv.setLetterSpacing(0.14f);
            tv.setPadding(UiUtils.dp(this, 16), UiUtils.dp(this, 8), UiUtils.dp(this, 16), UiUtils.dp(this, 8));
            tv.setOnClickListener(v -> launchEntry(v, e));
            wrap.addView(tv);
        }
    }

    private View buildCompactNode(final AppEntry entry) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        int px = UiUtils.dp(this, Math.min(46, prefs.getIconSizeDp()));
        HudIconView iv = new HudIconView(this, prefs);
        iv.setApp(entry);
        cell.addView(iv, new LinearLayout.LayoutParams(px, px));
        if (prefs.isShowAppLabels()) {
            String txt = prefs.isUppercaseLabels() ? entry.displayLabel.toUpperCase(Locale.US) : entry.displayLabel;
            TextView tv = UiUtils.label(this, prefs, txt, Math.max(8.5f, prefs.getLabelSizeSp() - 0.5f), prefs.getTextColor(), false);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(UiUtils.dp(this, 64), ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = UiUtils.dp(this, 2);
            cell.addView(tv, tlp);
        }
        cell.setOnClickListener(v -> launchEntry(v, entry));
        return cell;
    }

    private View buildDockRow(List<AppEntry> chunk, int cols) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(UiUtils.dp(this, 6), UiUtils.dp(this, 6), UiUtils.dp(this, 6), UiUtils.dp(this, 6));
        if (prefs.isShowDockBg()) {
            row.setBackground(new HudFrameDrawable(
                ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.65f),
                ThemePreset.withAlphaFloat(prefs.getPrimaryColor(), 0.55f), prefs.getAccentColor(),
                UiUtils.dp(this, 1), UiUtils.dp(this, 7), true
            ));
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = UiUtils.dp(this, 5);
        row.setLayoutParams(rlp);
        for (int i = 0; i < cols; i++) {
            if (i < chunk.size()) row.addView(buildCompactNode(chunk.get(i)), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            else row.addView(new View(this), new LinearLayout.LayoutParams(0, UiUtils.dp(this, 1), 1f));
        }
        return row;
    }

    private void launchEntry(View v, AppEntry e) {
        app.sound.haptic(v, false);
        app.sound.playOpen();
        if (reactorView != null) reactorView.triggerPulse();
        if (homeWaveform != null) homeWaveform.pulse();
        app.apps.launch(e);
    }

    private void updateClockAndTelemetry() {
        Date now = new Date();
        if (clockTv != null) {
            String pattern = prefs.is24Hour()
                ? (prefs.isShowSeconds() ? "HH:mm:ss" : "HH:mm")
                : (prefs.isShowSeconds() ? "hh:mm:ss a" : "hh:mm a");
            clockTv.setText(new SimpleDateFormat(pattern, Locale.US).format(now));
        }
        if (dateTv != null) {
            dateTv.setText(new SimpleDateFormat("EEEE // dd MMM yyyy", Locale.US).format(now).toUpperCase(Locale.US));
        }
        if (greetTv != null) {
            int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            String period = hr < 5 ? "LATE OPS" : (hr < 12 ? "GOOD MORNING" : (hr < 17 ? "GOOD AFTERNOON" : "GOOD EVENING"));
            greetTv.setText(period + ", " + prefs.getCallsign().toUpperCase(Locale.US));
        }

        TelemetryHelper.Snapshot s = TelemetryHelper.capture(this);
        if (intelTv != null) intelTv.setText(app.brain.getProactiveBrief(this));
        if (dialPwr != null) {
            dialPwr.update(s.batteryPct, (s.charging ? "⚡" : "") + s.batteryPct + "%",
                String.format(Locale.US, "%.1f°C", s.batteryTempC), !s.charging && s.batteryPct <= 18);
        }
        if (dialMem != null) {
            dialMem.update(s.ramUsedPct, s.ramUsedPct + "%",
                String.format(Locale.US, "%.1fG/%.0fG", s.ramUsedGb, s.ramTotalGb), s.ramUsedPct >= 86);
        }
        if (dialSto != null) {
            dialSto.update(s.storageUsedPct, String.format(Locale.US, "%.0fG", s.storageFreeGb),
                "FREE", s.storageUsedPct >= 92);
        }
        if (telemetryBatTv != null) {
            telemetryBatTv.setText((s.charging ? "⚡" : "") + s.batteryPct + "%");
            telemetryBatTv.setTextColor(s.charging ? prefs.getSuccessColor()
                : (s.batteryPct <= 18 ? prefs.getAlertColor() : prefs.getPrimaryColor()));
        }
        if (telemetryRamTv != null) telemetryRamTv.setText(s.ramUsedPct + "%");
        if (telemetryStoTv != null) telemetryStoTv.setText(String.format(Locale.US, "%.0fG", s.storageFreeGb));
        if (telemetryNetTv != null) telemetryNetTv.setText(s.netLabel);
        if (reactorView != null) reactorView.setTelemetry(s.batteryPct, s.charging, s.batteryPct + "%");
    }

    private void updateQuickButtons() {
        if (torchBtn != null) {
            boolean on = SystemActions.isTorchOn();
            int primary = prefs.getPrimaryColor();
            torchBtn.setTextColor(on ? Color.WHITE : primary);
            torchBtn.setBackground(new HudFrameDrawable(
                on ? ThemePreset.withAlphaFloat(primary, 0.30f) : prefs.getSurfaceColor(),
                on ? primary : ThemePreset.withAlphaFloat(primary, 0.55f), prefs.getAccentColor(),
                UiUtils.dp(this, 1.1f), UiUtils.dp(this, 6), on
            ));
        }
        if (audioBtn != null) audioBtn.setText(SystemActions.getRingerLabel(this));
    }

    private void openDrawer() {
        overlayLayer.removeAllViews();
        overlayLayer.addView(new AppDrawerSheet(this, app, new AppDrawerSheet.Host() {
            @Override public void onClose() { closeOverlay(); }
            @Override public void onDataChanged() { rebuildHome(); }
            @Override public void onRequestCustomize() { openCustomize(5); }
        }), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void openConsole() {
        overlayLayer.removeAllViews();
        overlayLayer.addView(new CommandConsoleSheet(this, app, new CommandConsoleSheet.Host() {
            @Override public void onClose() { closeOverlay(); }
            @Override public void onOpenDrawer() { openDrawer(); }
            @Override public void onOpenCustomize() { openCustomize(6); }
            @Override public void onRequestVoice() { SystemActions.startVoiceInput(LauncherActivity.this, REQ_VOICE); }
            @Override public void onThemeChanged() { rebuildHome(); openConsole(); }
        }), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void openCustomize(int tabIndex) {
        overlayLayer.removeAllViews();
        CustomizationSheet sheet = new CustomizationSheet(this, app, new CustomizationSheet.Host() {
            @Override public void onClose() { closeOverlay(); }
            @Override public void onChanged() { rebuildHome(); }
        });
        sheet.openTab(tabIndex);
        overlayLayer.addView(sheet, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void closeOverlay() {
        overlayLayer.removeAllViews();
        updateQuickButtons();
    }

    private void showBootSequence() {
        app.sound.playBoot();
        final LinearLayout boot = new LinearLayout(this);
        boot.setOrientation(LinearLayout.VERTICAL);
        boot.setGravity(Gravity.CENTER);
        boot.setBackgroundColor(prefs.getBaseBgColor());
        boot.setClickable(true);

        int primary = prefs.getPrimaryColor();
        int accent = prefs.getAccentColor();
        boot.addView(new ArcReactorView(this, prefs), new LinearLayout.LayoutParams(UiUtils.dp(this, 168), UiUtils.dp(this, 168)));

        TextView t1 = UiUtils.label(this, prefs, "J.A.R.V.I.S. OS v2.0", 19f, Color.WHITE, true);
        t1.setLetterSpacing(0.22f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = UiUtils.dp(this, 14);
        boot.addView(t1, tlp);

        final TextView t2 = UiUtils.label(this, prefs, "CALIBRATING HELMET HUD MATRIX...", 10f, accent, true);
        t2.setLetterSpacing(0.14f);
        boot.addView(t2);

        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(18);
        pb.getProgressDrawable().setTint(primary);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(UiUtils.dp(this, 224), UiUtils.dp(this, 6));
        pblp.topMargin = UiUtils.dp(this, 14);
        boot.addView(pb, pblp);

        overlayLayer.addView(boot, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        handler.postDelayed(() -> { pb.setProgress(52); t2.setText("NEURAL CORE [" + prefs.getAiShortLabel() + "] ONLINE..."); }, 360);
        handler.postDelayed(() -> { pb.setProgress(88); t2.setText("WELCOME BACK, " + prefs.getCallsign().toUpperCase(Locale.US)); }, 740);
        handler.postDelayed(() -> {
            pb.setProgress(100);
            boot.animate().alpha(0f).setDuration(300).withEndAction(() -> overlayLayer.removeView(boot)).start();
        }, 1120);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                openConsole();
                if (overlayLayer.getChildCount() > 0 && overlayLayer.getChildAt(0) instanceof CommandConsoleSheet) {
                    ((CommandConsoleSheet) overlayLayer.getChildAt(0)).execute(results.get(0));
                }
            }
        }
    }

    @Override public void onBackPressed() { if (overlayLayer.getChildCount() > 0) closeOverlay(); }

    @Override protected void onResume() {
        super.onResume();
        bgView.setActive(true);
        if (reactorView != null) reactorView.setActive(true);
        if (homeWaveform != null) homeWaveform.setActive(true);
        tickerRunning = true;
        handler.removeCallbacks(ticker);
        handler.post(ticker);
        updateQuickButtons();
    }

    @Override protected void onPause() {
        super.onPause();
        tickerRunning = false;
        handler.removeCallbacks(ticker);
        bgView.setActive(false);
        if (reactorView != null) reactorView.setActive(false);
        if (homeWaveform != null) homeWaveform.setActive(false);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(pkgReceiver); } catch (Exception ignored) {}
    }
}
