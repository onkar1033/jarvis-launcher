package com.jarvis.launcher.ui;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.jarvis.launcher.JarvisApp;
import com.jarvis.launcher.core.JarvisBrain;
import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;
import com.jarvis.launcher.fx.HudFrameDrawable;
import com.jarvis.launcher.fx.NeuralWaveformView;

import java.util.Arrays;
import java.util.List;

public class CommandConsoleSheet extends LinearLayout {
    public interface Host {
        void onClose();
        void onOpenDrawer();
        void onOpenCustomize();
        void onRequestVoice();
        void onThemeChanged();
    }

    private final JarvisApp app;
    private final LauncherPrefs prefs;
    private final Host host;
    private final LinearLayout logBox;
    private final ScrollView logScroll;
    private final LinearLayout chipsBox;
    private final EditText input;
    private final NeuralWaveformView waveform;
    private final TextView intentBadge;

    public CommandConsoleSheet(Context ctx, JarvisApp app, Host host) {
        super(ctx);
        this.app = app;
        this.prefs = app.prefs;
        this.host = host;

        setOrientation(LinearLayout.VERTICAL);
        setClickable(true);
        setBackgroundColor(ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.92f));
        setPadding(UiUtils.dp(ctx, 14), UiUtils.dp(ctx, 18), UiUtils.dp(ctx, 14), UiUtils.dp(ctx, 14));

        int primary = prefs.getPrimaryColor();
        int accent = prefs.getAccentColor();

        // Header
        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiUtils.label(ctx, prefs, ">> J.A.R.V.I.S. NEURAL SHELL", 12.5f, primary, true);
        title.setLetterSpacing(0.08f);
        hdr.addView(title, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView iqBadge = UiUtils.chip(ctx, prefs, prefs.getAiShortLabel(), true, v -> {
            app.sound.playTick();
            host.onOpenCustomize();
        });
        LayoutParams iqlp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iqlp.rightMargin = UiUtils.dp(ctx, 6);
        hdr.addView(iqBadge, iqlp);

        hdr.addView(UiUtils.hudButton(ctx, prefs, "CLOSE", false, v -> {
            app.voice.stop();
            app.sound.playTick();
            host.onClose();
        }));
        addView(hdr);

        // Live neural waveform strip + intent badge
        LinearLayout waveRow = new LinearLayout(ctx);
        waveRow.setOrientation(LinearLayout.HORIZONTAL);
        waveRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams wlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiUtils.dp(ctx, 26));
        wlp.topMargin = UiUtils.dp(ctx, 6);
        wlp.bottomMargin = UiUtils.dp(ctx, 6);

        waveform = new NeuralWaveformView(ctx, prefs);
        waveRow.addView(waveform, new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        intentBadge = UiUtils.label(ctx, prefs, "READY // " + prefs.getAiShortLabel(), 8.8f, accent, true);
        intentBadge.setPadding(UiUtils.dp(ctx, 8), 0, 0, 0);
        waveRow.addView(intentBadge);
        addView(waveRow, wlp);

        // Quick / Dynamic suggestion chips
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        chipsBox = new LinearLayout(ctx);
        chipsBox.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(chipsBox);
        addView(hsv, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setSuggestions(Arrays.asList("briefing", "diag", "its dark here", "15% of 4500", "theme quantum", "100 km to miles", "show notes", "help"));

        // Log area
        logScroll = new ScrollView(ctx);
        logScroll.setBackground(new HudFrameDrawable(
            ThemePreset.withAlphaFloat(0xFF000000, 0.62f),
            ThemePreset.withAlphaFloat(primary, 0.56f),
            accent, UiUtils.dp(ctx, 1.1f), UiUtils.dp(ctx, 8), true
        ));
        logScroll.setPadding(UiUtils.dp(ctx, 12), UiUtils.dp(ctx, 10), UiUtils.dp(ctx, 12), UiUtils.dp(ctx, 10));
        logBox = new LinearLayout(ctx);
        logBox.setOrientation(LinearLayout.VERTICAL);
        logScroll.addView(logBox);
        LayoutParams slp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = UiUtils.dp(ctx, 8);
        slp.bottomMargin = UiUtils.dp(ctx, 10);
        addView(logScroll, slp);

        // Input row
        LinearLayout inputRow = new LinearLayout(ctx);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        inputRow.setBackground(new HudFrameDrawable(
            ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.94f),
            primary, accent, UiUtils.dp(ctx, 1.3f), UiUtils.dp(ctx, 7), true
        ));
        inputRow.setPadding(UiUtils.dp(ctx, 10), UiUtils.dp(ctx, 6), UiUtils.dp(ctx, 8), UiUtils.dp(ctx, 6));

        inputRow.addView(UiUtils.label(ctx, prefs, ">> ", 14f, accent, true));

        input = new EditText(ctx);
        input.setHint("Ask naturally, launch app, math, note...");
        input.setHintTextColor(prefs.getMutedColor());
        input.setTextColor(Color.WHITE);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        input.setTypeface(prefs.getTypeface(false));
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE
                || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                submit();
                return true;
            }
            return false;
        });
        inputRow.addView(input, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView micBtn = UiUtils.chip(ctx, prefs, "MIC", false, v -> {
            app.sound.playTick();
            waveform.pulse();
            host.onRequestVoice();
        });
        LayoutParams mlp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.rightMargin = UiUtils.dp(ctx, 6);
        inputRow.addView(micBtn, mlp);

        inputRow.addView(UiUtils.chip(ctx, prefs, "RUN", true, v -> submit()));
        addView(inputRow, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        logLine("AI", "J.A.R.V.I.S. " + prefs.getAiShortLabel() + " online. Natural language active, " + prefs.getCallsign() + ".", primary);
        logLine("INTEL", app.brain.getProactiveBrief(ctx), accent);
    }

    private void setSuggestions(List<String> items) {
        chipsBox.removeAllViews();
        for (String s : items) {
            TextView c = UiUtils.chip(getContext(), prefs, s.toUpperCase(), false, v -> {
                app.sound.playTick();
                execute(s);
            });
            LayoutParams clp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = UiUtils.dp(getContext(), 6);
            chipsBox.addView(c, clp);
        }
    }

    private void submit() {
        String cmd = input.getText().toString().trim();
        input.setText("");
        if (!cmd.isEmpty()) execute(cmd);
    }

    public void execute(String raw) {
        String cmd = raw.trim();
        if (cmd.isEmpty()) return;
        waveform.pulse();
        logLine(prefs.getCallsign(), "> " + cmd, Color.WHITE);

        JarvisBrain.Response res = app.brain.process(getContext(), cmd);
        intentBadge.setText(res.intent + " [" + res.confidence + "%]");

        if (res.clearLog) {
            logBox.removeAllViews();
            logLine("SYS", "Neural buffer purged.", prefs.getMutedColor());
            return;
        }

        for (JarvisBrain.Line line : res.lines) {
            logLine(line.tag, line.text, colorFor(line.kind));
        }
        if (res.speech != null) app.voice.speak(res.speech);
        if (!res.suggestions.isEmpty()) setSuggestions(res.suggestions);

        if (res.intent.equals("FALLBACK")) app.sound.playAlert();
        else if (res.closeConsole || res.openDrawer || res.openCustomize) app.sound.playOpen();
        else app.sound.playConfirm();

        if (res.openDrawer) { host.onOpenDrawer(); return; }
        if (res.openCustomize) { host.onOpenCustomize(); return; }
        if (res.uiChanged) host.onThemeChanged();
        if (res.closeConsole) host.onClose();
    }

    private int colorFor(String kind) {
        if ("primary".equals(kind)) return prefs.getPrimaryColor();
        if ("accent".equals(kind)) return prefs.getAccentColor();
        if ("ok".equals(kind)) return prefs.getSuccessColor();
        if ("alert".equals(kind)) return prefs.getAlertColor();
        if ("muted".equals(kind)) return prefs.getMutedColor();
        return prefs.getTextColor();
    }

    private void logLine(String tag, String msg, int color) {
        TextView tv = UiUtils.label(getContext(), prefs, "[" + tag + "] " + msg, 11.2f, color, false);
        tv.setPadding(0, UiUtils.dp(getContext(), 2.5f), 0, UiUtils.dp(getContext(), 2.5f));
        logBox.addView(tv);
        logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        waveform.setActive(false);
    }
}
