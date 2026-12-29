package com.jarvis.launcher.fx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.SystemClock;
import android.view.View;

import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;

import java.util.Random;

public class HudBackgroundView extends View {
    private final LauncherPrefs prefs;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint();
    private final Path hexPath = new Path();

    private final float[] px;
    private final float[] py;
    private final float[] pSpeed;
    private final float[] pSize;
    private final float[] pAlpha;
    private static final int PARTICLE_COUNT = 38;

    private boolean active = true;
    private long lastTime = 0;
    private float phase = 0f;
    private int lastW = 0, lastH = 0, lastPrimary = 0, lastSecondary = 0, lastBg = 0;
    private RadialGradient vignetteShader;

    public HudBackgroundView(Context context, LauncherPrefs prefs) {
        super(context);
        this.prefs = prefs;
        Random rng = new Random(1033L);
        px = new float[PARTICLE_COUNT];
        py = new float[PARTICLE_COUNT];
        pSpeed = new float[PARTICLE_COUNT];
        pSize = new float[PARTICLE_COUNT];
        pAlpha = new float[PARTICLE_COUNT];
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            px[i] = rng.nextFloat();
            py[i] = rng.nextFloat();
            pSpeed[i] = 0.009f + rng.nextFloat() * 0.025f;
            pSize[i] = 1.4f + rng.nextFloat() * 2.4f;
            pAlpha[i] = 0.28f + rng.nextFloat() * 0.56f;
        }
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) {
            lastTime = SystemClock.uptimeMillis();
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        if (lastTime == 0) lastTime = now;
        float dt = Math.min(0.05f, (now - lastTime) / 1000f);
        lastTime = now;

        float speedMul = prefs.getAnimSpeed() / 100f;
        if (active && speedMul > 0f) phase += dt * speedMul;

        int primary = prefs.getPrimaryColor();
        int secondary = prefs.getSecondaryColor();
        int accent = prefs.getAccentColor();
        int bgColor = prefs.getBgColorWithOpacity();
        String mode = prefs.getBgMode();
        float gridAlpha = prefs.getGridOpacity() / 100f;
        float d = getResources().getDisplayMetrics().density;

        // 1. Multi-stop ambient atmospheric base
        bgPaint.setShader(null);
        bgPaint.setColor(bgColor);
        canvas.drawRect(0, 0, w, h, bgPaint);

        if (!"WALLPAPER".equals(mode)) {
            bgPaint.setShader(new RadialGradient(
                w * 0.5f, h * 0.44f, Math.max(w, h) * 0.65f,
                new int[]{
                    ThemePreset.withAlphaFloat(secondary, 0.16f),
                    ThemePreset.withAlphaFloat(accent, 0.04f),
                    0x00000000
                },
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
            ));
            canvas.drawRect(0, 0, w, h, bgPaint);
            bgPaint.setShader(null);
        }

        // 2. Backdrop pattern layer
        if ("PERSPECTIVE_GRID".equals(mode)) {
            drawPerspectiveGrid(canvas, w, h, primary, secondary, accent, gridAlpha, d);
        } else if ("CARBON_GRID".equals(mode)) {
            drawCarbonGrid(canvas, w, h, primary, secondary, gridAlpha, d);
        } else if ("HEX_MATRIX".equals(mode)) {
            drawHexMatrix(canvas, w, h, primary, secondary, accent, gridAlpha, d);
        } else if ("RADAR_SWEEP".equals(mode)) {
            drawRadarBg(canvas, w, h, primary, accent, gridAlpha);
        } else if ("CIRCUIT_BOARD".equals(mode)) {
            drawCircuitBoard(canvas, w, h, primary, secondary, accent, gridAlpha, d);
        } else if ("STARFIELD".equals(mode)) {
            drawStarfield(canvas, w, h, primary, accent, gridAlpha);
        }

        // 3. Dual-color holographic radar sweep rings
        if (prefs.isRadarOverlay() && !"WALLPAPER".equals(mode)) {
            float cx = w * 0.5f;
            float cy = h * 0.45f;
            float maxR = Math.min(w, h) * 0.58f;
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.1f * d);
            paint.setColor(ThemePreset.withAlphaFloat(primary, 0.10f));
            canvas.drawCircle(cx, cy, maxR * 0.60f, paint);
            paint.setColor(ThemePreset.withAlphaFloat(secondary, 0.12f));
            canvas.drawCircle(cx, cy, maxR * 0.86f, paint);
            paint.setColor(ThemePreset.withAlphaFloat(accent, 0.09f));
            canvas.drawCircle(cx, cy, maxR * 1.06f, paint);

            float deg = (phase * 22f) % 360f;
            canvas.save();
            canvas.rotate(deg, cx, cy);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new SweepGradient(cx, cy,
                new int[]{0x00000000, 0x00000000, ThemePreset.withAlphaFloat(secondary, 0.05f), ThemePreset.withAlphaFloat(primary, 0.13f)},
                new float[]{0f, 0.78f, 0.90f, 1f}));
            canvas.drawCircle(cx, cy, maxR * 1.06f, paint);
            paint.setShader(null);
            canvas.restore();
        }

        // 4. Drifting neural constellation particles
        if (prefs.isParticles()) {
            float[] sx = new float[PARTICLE_COUNT];
            float[] sy = new float[PARTICLE_COUNT];
            paint.setShader(null);
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                float y = (py[i] - phase * pSpeed[i]) % 1f;
                if (y < 0f) y += 1f;
                float x = px[i] + (float) Math.sin(phase * 0.7f + i * 1.3f) * 0.015f;
                sx[i] = x * w;
                sy[i] = y * h;
            }
            // Connecting hairline links between nearby nodes
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(0.9f * d);
            float maxDist = 78f * d;
            for (int i = 0; i < 20; i++) {
                for (int j = i + 1; j < 20; j++) {
                    float dx = sx[i] - sx[j];
                    float dy = sy[i] - sy[j];
                    float distSq = dx * dx + dy * dy;
                    if (distSq < maxDist * maxDist) {
                        float fade = 1f - ((float) Math.sqrt(distSq) / maxDist);
                        paint.setColor(ThemePreset.withAlphaFloat(i % 5 == 0 ? accent : primary, fade * 0.18f));
                        canvas.drawLine(sx[i], sy[i], sx[j], sy[j], paint);
                    }
                }
            }
            // Glowing node dots
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                int col = (i % 7 == 0) ? accent : (i % 3 == 0 ? secondary : primary);
                paint.setColor(ThemePreset.withAlphaFloat(col, pAlpha[i] * 0.65f));
                canvas.drawCircle(sx[i], sy[i], pSize[i] * d * 0.55f, paint);
            }
        }

        // 5. Floating micro HUD telemetry coordinates & azimuth scale
        if (prefs.isShowHudCoords() && !"WALLPAPER".equals(mode)) {
            drawHudMicroDetails(canvas, w, h, primary, secondary, accent, d);
        }

        // 6. Scanlines + dual sweep bar
        if (prefs.isScanlines()) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f);
            paint.setColor(0x16000000);
            float step = Math.max(4f, 5f * d * 0.72f);
            for (float y = 0; y < h; y += step) canvas.drawLine(0, y, w, y, paint);

            float scanY = ((phase * 0.11f) % 1f) * h;
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, scanY - 14f * d, 0, scanY + 2f * d,
                new int[]{0x00000000, ThemePreset.withAlphaFloat(primary, 0.14f), ThemePreset.withAlphaFloat(accent, 0.22f)},
                new float[]{0f, 0.85f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, scanY - 14f * d, w, scanY + 2f * d, paint);
            paint.setShader(null);
        }

        // 7. Radial chromatic vignette
        if (prefs.isVignette()) {
            if (vignetteShader == null || lastW != w || lastH != h || lastBg != bgColor || lastPrimary != primary || lastSecondary != secondary) {
                lastW = w; lastH = h; lastBg = bgColor; lastPrimary = primary; lastSecondary = secondary;
                vignetteShader = new RadialGradient(
                    w * 0.5f, h * 0.45f, Math.max(w, h) * 0.78f,
                    new int[]{0x00000000, ThemePreset.withAlphaFloat(secondary, 0.08f), 0xA8000000},
                    new float[]{0.32f, 0.70f, 1f},
                    Shader.TileMode.CLAMP
                );
            }
            bgPaint.setShader(vignetteShader);
            canvas.drawRect(0, 0, w, h, bgPaint);
            bgPaint.setShader(null);
        }

        // 8. Tactical corner framing brackets with accent ticks
        if (prefs.isCornerBrackets()) {
            drawCornerBrackets(canvas, w, h, primary, accent, d);
        }

        if (active && speedMul > 0f) {
            postInvalidateDelayed(33);
        }
    }

    private void drawPerspectiveGrid(Canvas canvas, int w, int h, int primary, int secondary, int accent, float alpha, float d) {
        if (alpha <= 0.01f) return;
        float horizonY = h * 0.46f;
        float cx = w * 0.5f;

        // Subtle horizon glow band
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, horizonY - 40f * d, 0, horizonY + 40f * d,
            new int[]{0x00000000, ThemePreset.withAlphaFloat(primary, alpha * 0.25f), ThemePreset.withAlphaFloat(accent, alpha * 0.14f), 0x00000000},
            new float[]{0f, 0.48f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, horizonY - 40f * d, w, horizonY + 40f * d, paint);
        paint.setShader(null);

        // Moving horizontal perspective lines (bottom deck)
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.1f * d);
        float scroll = (phase * 0.45f) % 1f;
        for (int i = 0; i < 12; i++) {
            float t = (i + scroll) / 12f;
            float y = horizonY + (t * t) * (h - horizonY);
            paint.setColor(ThemePreset.withAlphaFloat(i % 4 == 0 ? accent : primary, alpha * (0.15f + 0.55f * t)));
            canvas.drawLine(0, y, w, y, paint);
        }

        // Converging vertical perspective rays
        for (int i = -7; i <= 7; i++) {
            float botX = cx + i * (w * 0.145f);
            paint.setColor(ThemePreset.withAlphaFloat(Math.abs(i) % 3 == 0 ? secondary : primary, alpha * 0.40f));
            canvas.drawLine(cx, horizonY, botX, h, paint);
        }

        // Upper ceiling faint mirror grid
        for (int i = 0; i < 7; i++) {
            float t = ((i + scroll * 0.6f) % 7f) / 7f;
            float y = horizonY - (t * t) * horizonY * 0.92f;
            paint.setColor(ThemePreset.withAlphaFloat(secondary, alpha * (0.06f + 0.18f * t)));
            canvas.drawLine(0, y, w, y, paint);
        }
        // Faint horizon line
        paint.setStrokeWidth(1.5f * d);
        paint.setColor(ThemePreset.withAlphaFloat(accent, alpha * 0.5f));
        canvas.drawLine(w * 0.08f, horizonY, w * 0.92f, horizonY, paint);
    }

    private void drawCarbonGrid(Canvas canvas, int w, int h, int primary, int secondary, float alpha, float d) {
        if (alpha <= 0.01f) return;
        float step = 34f * d;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        paint.setColor(ThemePreset.withAlphaFloat(primary, alpha * 0.24f));
        for (float x = 0; x < w; x += step) canvas.drawLine(x, 0, x, h, paint);
        for (float y = 0; y < h; y += step) canvas.drawLine(0, y, w, y, paint);
        paint.setColor(ThemePreset.withAlphaFloat(secondary, alpha * 0.55f));
        float cross = 3.5f * d;
        for (float x = step; x < w; x += step * 2f) {
            for (float y = step; y < h; y += step * 2f) {
                canvas.drawLine(x - cross, y, x + cross, y, paint);
                canvas.drawLine(x, y - cross, x, y + cross, paint);
            }
        }
    }

    private void drawHexMatrix(Canvas canvas, int w, int h, int primary, int secondary, int accent, float alpha, float d) {
        if (alpha <= 0.01f) return;
        float r = 26f * d;
        float dx = r * 1.5f;
        float dy = (float) (Math.sqrt(3) * r);
        paint.setShader(null);
        int col = 0;
        for (float x = -r; x < w + r; x += dx, col++) {
            float yOff = (col % 2 == 0) ? 0f : dy * 0.5f;
            int row = 0;
            for (float y = -r + yOff; y < h + r; y += dy, row++) {
                hexPath.reset();
                for (int k = 0; k < 6; k++) {
                    double a = Math.PI / 3.0 * k;
                    float hx = x + (float) Math.cos(a) * r;
                    float hy = y + (float) Math.sin(a) * r;
                    if (k == 0) hexPath.moveTo(hx, hy);
                    else hexPath.lineTo(hx, hy);
                }
                hexPath.close();
                float wave = (float) Math.sin(phase * 1.8f + col * 0.6f + row * 0.45f);
                if (wave > 0.82f) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(ThemePreset.withAlphaFloat((col + row) % 3 == 0 ? accent : secondary, alpha * 0.16f));
                    canvas.drawPath(hexPath, paint);
                }
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1f);
                paint.setColor(ThemePreset.withAlphaFloat(wave > 0.6f ? primary : secondary, alpha * 0.30f));
                canvas.drawPath(hexPath, paint);
            }
        }
    }

    private void drawRadarBg(Canvas canvas, int w, int h, int primary, int accent, float alpha) {
        if (alpha <= 0.01f) return;
        float cx = w * 0.5f, cy = h * 0.45f;
        float maxR = (float) Math.hypot(w, h) * 0.62f;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        for (int i = 1; i <= 8; i++) {
            paint.setColor(ThemePreset.withAlphaFloat(i % 3 == 0 ? accent : primary, alpha * 0.34f));
            canvas.drawCircle(cx, cy, maxR * (i / 8f), paint);
        }
        for (int a = 0; a < 12; a++) {
            double rad = Math.toRadians(a * 30);
            paint.setColor(ThemePreset.withAlphaFloat(primary, alpha * 0.25f));
            canvas.drawLine(cx, cy, cx + (float) Math.cos(rad) * maxR, cy + (float) Math.sin(rad) * maxR, paint);
        }
    }

    private void drawCircuitBoard(Canvas canvas, int w, int h, int primary, int secondary, int accent, float alpha, float d) {
        if (alpha <= 0.01f) return;
        float unit = 42f * d;
        paint.setShader(null);
        paint.setStrokeWidth(1.4f);
        Random r = new Random(77L);
        int cols = (int) (w / unit) + 2;
        int rows = (int) (h / unit) + 2;
        for (int cx = 0; cx < cols; cx++) {
            for (int ry = 0; ry < rows; ry++) {
                float x = cx * unit, y = ry * unit;
                int v = r.nextInt(4);
                int col = (v == 3) ? accent : (v == 2 ? secondary : primary);
                paint.setColor(ThemePreset.withAlphaFloat(col, alpha * 0.36f));
                paint.setStyle(Paint.Style.STROKE);
                if (v == 0) {
                    canvas.drawLine(x, y, x + unit * 0.6f, y, paint);
                    canvas.drawLine(x + unit * 0.6f, y, x + unit, y + unit * 0.4f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(x, y, 2.2f * d, paint);
                } else if (v == 1 || v == 3) {
                    canvas.drawLine(x, y, x, y + unit * 0.68f, paint);
                    canvas.drawLine(x, y + unit * 0.68f, x + unit * 0.32f, y + unit, paint);
                    canvas.drawCircle(x + unit * 0.32f, y + unit, 2.6f * d, paint);
                }
            }
        }
    }

    private void drawStarfield(Canvas canvas, int w, int h, int primary, int accent, float alpha) {
        if (alpha <= 0.01f) return;
        float cx = w * 0.5f, cy = h * 0.45f;
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        Random rng = new Random(42L);
        for (int i = 0; i < 72; i++) {
            float angle = rng.nextFloat() * (float) (Math.PI * 2);
            float dist = (rng.nextFloat() + phase * 0.04f * (0.5f + rng.nextFloat())) % 1f;
            float r = dist * Math.max(w, h) * 0.72f;
            float sx = cx + (float) Math.cos(angle) * r;
            float sy = cy + (float) Math.sin(angle) * r;
            paint.setColor(ThemePreset.withAlphaFloat(i % 6 == 0 ? accent : primary, alpha * dist * 0.92f));
            canvas.drawCircle(sx, sy, 1f + dist * 2.5f, paint);
        }
    }

    private void drawHudMicroDetails(Canvas canvas, int w, int h, int primary, int secondary, int accent, float d) {
        // Side vertical elevation/pitch ladders
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f * d);
        float top = h * 0.24f, bot = h * 0.72f;
        int ticks = 14;
        for (int i = 0; i <= ticks; i++) {
            float y = top + (bot - top) * (i / (float) ticks);
            boolean major = (i % 4 == 0);
            float len = (major ? 10f : 5f) * d;
            paint.setColor(ThemePreset.withAlphaFloat(major ? accent : primary, major ? 0.55f : 0.25f));
            canvas.drawLine(6f * d, y, 6f * d + len, y, paint);
            canvas.drawLine(w - 6f * d - len, y, w - 6f * d, y, paint);
        }

        // Micro floating coordinates
        textPaint.setTypeface(prefs.getTypeface(true));
        textPaint.setTextSize(7.5f * d);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setColor(ThemePreset.withAlphaFloat(primary, 0.44f));
        float drift = (float) Math.sin(phase * 0.4f) * 0.08f;
        canvas.drawText(String.format("AZM:%03.0f°", (phase * 14f) % 360f), 14f * d, top - 6f * d, textPaint);
        textPaint.setColor(ThemePreset.withAlphaFloat(accent, 0.48f));
        canvas.drawText(String.format("GEO:%.2fN", 19.07f + drift), 14f * d, bot + 11f * d, textPaint);

        textPaint.setTextAlign(Paint.Align.RIGHT);
        textPaint.setColor(ThemePreset.withAlphaFloat(secondary, 0.50f));
        canvas.drawText("SEC:OMEGA", w - 14f * d, top - 6f * d, textPaint);
        textPaint.setColor(ThemePreset.withAlphaFloat(primary, 0.44f));
        canvas.drawText(prefs.getAiShortLabel(), w - 14f * d, bot + 11f * d, textPaint);
    }

    private void drawCornerBrackets(Canvas canvas, int w, int h, int primary, int accent, float d) {
        float pad = 8f * d;
        float len = 28f * d;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.2f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.78f));

        // Top-left
        canvas.drawLine(pad, pad, pad + len, pad, paint);
        canvas.drawLine(pad, pad, pad, pad + len, paint);
        // Top-right
        canvas.drawLine(w - pad - len, pad, w - pad, pad, paint);
        canvas.drawLine(w - pad, pad, w - pad, pad + len, paint);
        // Bottom-left
        canvas.drawLine(pad, h - pad, pad + len, h - pad, paint);
        canvas.drawLine(pad, h - pad - len, pad, h - pad, paint);
        // Bottom-right
        canvas.drawLine(w - pad - len, h - pad, w - pad, h - pad, paint);
        canvas.drawLine(w - pad, h - pad - len, w - pad, h - pad, paint);

        // Accent inner corner dots/bars
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(accent, 0.85f));
        canvas.drawRect(pad + len + 4 * d, pad - 1 * d, pad + len + 12 * d, pad + 2 * d, paint);
        canvas.drawRect(w - pad - len - 12 * d, pad - 1 * d, w - pad - len - 4 * d, pad + 2 * d, paint);
        canvas.drawRect(pad + len + 4 * d, h - pad - 2 * d, pad + len + 12 * d, h - pad + 1 * d, paint);
        canvas.drawRect(w - pad - len - 12 * d, h - pad - 2 * d, w - pad - len - 4 * d, h - pad + 1 * d, paint);

        // Micro telemetry connecting hairline
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.24f));
        canvas.drawLine(pad + len + 16 * d, pad, w - pad - len - 16 * d, pad, paint);
        canvas.drawLine(pad + len + 16 * d, h - pad, w - pad - len - 16 * d, h - pad, paint);
    }
}
