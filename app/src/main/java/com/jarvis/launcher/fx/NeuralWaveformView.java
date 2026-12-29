package com.jarvis.launcher.fx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;

/** Animated multi-color neural activity spectrum visualizer inspired by J.A.R.V.I.S. speech waveforms. */
public class NeuralWaveformView extends View {
    private final LauncherPrefs prefs;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean active = true;
    private float phase = 0f;
    private float boost = 0f;
    private long lastTime = 0;
    private static final int BARS = 28;

    public NeuralWaveformView(Context context, LauncherPrefs prefs) {
        super(context);
        this.prefs = prefs;
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) { lastTime = SystemClock.uptimeMillis(); invalidate(); }
    }

    public void pulse() {
        this.boost = 1f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        if (lastTime == 0) lastTime = now;
        float dt = Math.min(0.05f, (now - lastTime) / 1000f);
        lastTime = now;

        float animMul = prefs.getAnimSpeed() / 100f;
        if (active && animMul > 0f) phase += dt * 3.8f * animMul;
        if (boost > 0f) boost = Math.max(0f, boost - dt * 2.2f);

        int primary = prefs.getPrimaryColor();
        int secondary = prefs.getSecondaryColor();
        int accent = prefs.getAccentColor();
        float d = getResources().getDisplayMetrics().density;

        float cy = h * 0.5f;
        float slotW = w / (float) BARS;
        float barW = Math.max(2f * d, slotW * 0.52f);

        // Baseline hairline
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.25f));
        canvas.drawLine(0, cy, w, cy, paint);

        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < BARS; i++) {
            float norm = (i / (float) (BARS - 1));
            float env = (float) Math.sin(norm * Math.PI); // taller in center
            float wave = Math.abs((float) Math.sin(phase + i * 0.55f) * 0.55f
                + (float) Math.cos(phase * 1.4f - i * 0.35f) * 0.45f);
            float amp = (0.14f + wave * (0.62f + boost * 0.42f)) * (0.35f + 0.65f * env);
            float halfH = Math.max(1.8f * d, amp * (h * 0.48f));
            float x = i * slotW + (slotW - barW) * 0.5f;

            int col = amp > 0.64f ? accent : (amp > 0.38f ? primary : secondary);
            paint.setColor(ThemePreset.withAlphaFloat(col, 0.85f));
            canvas.drawRect(x, cy - halfH, x + barW, cy + halfH, paint);
        }

        if (active && animMul > 0f) postInvalidateDelayed(36);
    }
}
