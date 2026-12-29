package com.jarvis.launcher.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;
import com.jarvis.launcher.fx.HudFrameDrawable;

public class UiUtils {
    public static int dp(Context ctx, float v) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics()));
    }

    public static TextView label(Context ctx, LauncherPrefs prefs, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(prefs.getTypeface(bold));
        return tv;
    }

    public static TextView hudButton(Context ctx, LauncherPrefs prefs, String text, boolean active, View.OnClickListener onClick) {
        int primary = prefs.getPrimaryColor();
        int fill = active ? ThemePreset.withAlphaFloat(primary, 0.24f) : prefs.getSurfaceColor();
        int border = active ? primary : ThemePreset.withAlphaFloat(primary, 0.55f);

        TextView tv = label(ctx, prefs, text, 11f, active ? Color.WHITE : primary, active);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        tv.setBackground(new HudFrameDrawable(fill, border, dp(ctx, 1.1f), dp(ctx, 6), active));
        tv.setOnClickListener(onClick);
        return tv;
    }

    public static TextView chip(Context ctx, LauncherPrefs prefs, String text, boolean active, View.OnClickListener onClick) {
        int primary = prefs.getPrimaryColor();
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(ctx, 4));
        gd.setColor(active ? ThemePreset.withAlphaFloat(primary, 0.28f) : ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.72f));
        gd.setStroke(dp(ctx, active ? 1.5f : 1f), active ? primary : ThemePreset.withAlphaFloat(primary, 0.35f));

        TextView tv = label(ctx, prefs, text, 11f, active ? Color.WHITE : prefs.getTextColor(), active);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 11), dp(ctx, 7), dp(ctx, 11), dp(ctx, 7));
        tv.setBackground(gd);
        tv.setOnClickListener(onClick);
        return tv;
    }

    public static View divider(Context ctx, LauncherPrefs prefs) {
        View v = new View(ctx);
        v.setBackgroundColor(ThemePreset.withAlphaFloat(prefs.getPrimaryColor(), 0.22f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1));
        lp.topMargin = dp(ctx, 8);
        lp.bottomMargin = dp(ctx, 8);
        v.setLayoutParams(lp);
        return v;
    }

    public static LinearLayout sectionCard(Context ctx, LauncherPrefs prefs, String title) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        card.setBackground(new HudFrameDrawable(
            ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.72f),
            ThemePreset.withAlphaFloat(prefs.getPrimaryColor(), 0.52f),
            dp(ctx, 1), dp(ctx, 8), true
        ));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 10);
        card.setLayoutParams(lp);

        if (title != null && !title.isEmpty()) {
            TextView tv = label(ctx, prefs, "// " + title.toUpperCase(), 11f, prefs.getPrimaryColor(), true);
            tv.setLetterSpacing(0.12f);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.bottomMargin = dp(ctx, 8);
            card.addView(tv, tlp);
        }
        return card;
    }

    public static LinearLayout toggleRow(
            Context ctx, LauncherPrefs prefs, String title, boolean checked, final ToggleCallback cb) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));

        TextView label = label(ctx, prefs, title, 12f, prefs.getTextColor(), false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(label, llp);

        final TextView pill = new TextView(ctx);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        pill.setTypeface(prefs.getTypeface(true));
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(ctx, 12), dp(ctx, 5), dp(ctx, 12), dp(ctx, 5));
        final boolean[] state = new boolean[]{checked};
        updateTogglePill(ctx, prefs, pill, state[0]);

        View.OnClickListener flip = v -> {
            state[0] = !state[0];
            updateTogglePill(ctx, prefs, pill, state[0]);
            cb.onChanged(state[0]);
        };
        row.setOnClickListener(flip);
        pill.setOnClickListener(flip);
        row.addView(pill);
        return row;
    }

    private static void updateTogglePill(Context ctx, LauncherPrefs prefs, TextView pill, boolean on) {
        int primary = prefs.getPrimaryColor();
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(ctx, 4));
        gd.setColor(on ? ThemePreset.withAlphaFloat(primary, 0.30f) : 0x33000000);
        gd.setStroke(dp(ctx, 1.2f), on ? primary : ThemePreset.withAlphaFloat(prefs.getMutedColor(), 0.45f));
        pill.setBackground(gd);
        pill.setText(on ? "ON" : "OFF");
        pill.setTextColor(on ? Color.WHITE : prefs.getMutedColor());
    }

    public static LinearLayout sliderRow(
            Context ctx, LauncherPrefs prefs, String title, int min, int max, int value, final String suffix,
            final SliderCallback cb) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0, dp(ctx, 5), 0, dp(ctx, 5));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(label(ctx, prefs, title, 12f, prefs.getTextColor(), false),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView readout = label(ctx, prefs, value + suffix, 11.5f, prefs.getPrimaryColor(), true);
        top.addView(readout);
        wrap.addView(top);

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(Math.max(1, max - min));
        sb.setProgress(Math.max(0, Math.min(max - min, value - min)));
        sb.getProgressDrawable().setTint(prefs.getPrimaryColor());
        sb.getThumb().setTint(prefs.getPrimaryColor());
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int v = min + progress;
                readout.setText(v + suffix);
                if (fromUser) cb.onChanged(v);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        wrap.addView(sb, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    public interface ToggleCallback { void onChanged(boolean value); }
    public interface SliderCallback { void onChanged(int value); }
}
