package com.jarvis.launcher.fx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;

/** Compact circular holographic telemetry gauge (PWR / MEM / STO) with multi-color arc & calibration ticks. */
public class HudTelemetryDialView extends View {
    private final LauncherPrefs prefs;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private String label = "PWR";
    private String valueText = "--%";
    private String subText = "";
    private int percent = 0;
    private boolean warn = false;

    public HudTelemetryDialView(Context context, LauncherPrefs prefs, String label) {
        super(context);
        this.prefs = prefs;
        this.label = label;
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void update(int percent, String valueText, String subText, boolean warn) {
        this.percent = Math.max(0, Math.min(100, percent));
        this.valueText = valueText;
        this.subText = subText;
        this.warn = warn;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float cx = w * 0.5f, cy = h * 0.5f;
        float r = Math.min(w, h) * 0.41f;
        int primary = prefs.getPrimaryColor();
        int secondary = prefs.getSecondaryColor();
        int accent = prefs.getAccentColor();
        int activeCol = warn ? prefs.getAlertColor() : (percent > 80 && "MEM".equals(label) ? accent : primary);

        // Background translucent plate
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.62f));
        canvas.drawCircle(cx, cy, r * 1.05f, paint);

        // Calibration ticks
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f * d);
        for (int i = 0; i < 16; i++) {
            double a = Math.toRadians(135 + i * (270.0 / 15.0));
            paint.setColor(ThemePreset.withAlphaFloat(i % 5 == 0 ? accent : secondary, 0.55f));
            canvas.drawLine(
                cx + (float) Math.cos(a) * (r * 0.78f), cy + (float) Math.sin(a) * (r * 0.78f),
                cx + (float) Math.cos(a) * (r * 0.90f), cy + (float) Math.sin(a) * (r * 0.90f), paint);
        }

        // Arc track
        oval.set(cx - r, cy - r, cx + r, cy + r);
        paint.setStrokeWidth(3.2f * d);
        paint.setColor(ThemePreset.withAlphaFloat(secondary, 0.28f));
        canvas.drawArc(oval, 135, 270, false, paint);

        // Progress arc
        paint.setColor(activeCol);
        canvas.drawArc(oval, 135, 270f * (percent / 100f), false, paint);

        // Text readout
        textPaint.setTypeface(prefs.getTypeface(true));
        textPaint.setTextSize(8.2f * d);
        textPaint.setColor(ThemePreset.withAlphaFloat(accent, 0.9f));
        canvas.drawText(label, cx, cy - 6.5f * d, textPaint);

        textPaint.setTextSize(10.5f * d);
        textPaint.setColor(Color.WHITE);
        canvas.drawText(valueText, cx, cy + 4.5f * d, textPaint);

        if (subText != null && !subText.isEmpty()) {
            textPaint.setTypeface(prefs.getTypeface(false));
            textPaint.setTextSize(6.6f * d);
            textPaint.setColor(prefs.getMutedColor());
            canvas.drawText(subText, cx, cy + 13.5f * d, textPaint);
        }
    }
}
