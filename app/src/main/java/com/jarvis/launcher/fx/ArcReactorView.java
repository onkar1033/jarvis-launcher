package com.jarvis.launcher.fx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;

public class ArcReactorView extends View {
    private final LauncherPrefs prefs;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final Path triPath = new Path();

    private boolean active = true;
    private long lastTime = 0;
    private float angle = 0f;
    private float pulseTime = 0f;
    private float shockwave = 0f;
    private float shockwave2 = 0f;
    private int batteryPct = 100;
    private boolean charging = false;
    private String coreLabel = "ONLINE";

    public ArcReactorView(Context context, LauncherPrefs prefs) {
        super(context);
        this.prefs = prefs;
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setActive(boolean active) {
        this.active = active;
        if (active) {
            lastTime = SystemClock.uptimeMillis();
            invalidate();
        }
    }

    public void setTelemetry(int batteryPct, boolean charging, String coreLabel) {
        this.batteryPct = batteryPct;
        this.charging = charging;
        this.coreLabel = coreLabel != null ? coreLabel : "ONLINE";
    }

    public void triggerPulse() {
        this.shockwave = 0.01f;
        this.shockwave2 = -0.18f;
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
        float rotSpeed = prefs.getReactorSpeed() / 100f;
        if (active) {
            angle += dt * 36f * rotSpeed * Math.max(0f, animMul);
            pulseTime += dt * Math.max(0.2f, animMul);
            if (shockwave > 0f) { shockwave += dt * 2.1f; if (shockwave >= 1f) shockwave = 0f; }
            if (shockwave2 != 0f) { shockwave2 += dt * 1.9f; if (shockwave2 >= 1f) shockwave2 = 0f; }
        }

        float cx = w * 0.5f, cy = h * 0.5f;
        float sizeScale = prefs.getReactorSize() / 100f;
        float maxR = Math.min(w, h) * 0.43f * Math.min(1.12f, Math.max(0.55f, sizeScale));
        float glowMul = prefs.getReactorGlow() / 100f;
        int primary = prefs.getPrimaryColor();
        int secondary = prefs.getSecondaryColor();
        int accent = prefs.getAccentColor();
        int ok = prefs.getSuccessColor();
        String style = prefs.getReactorStyle();
        float d = getResources().getDisplayMetrics().density;
        float breathe = 0.89f + 0.11f * (float) Math.sin(pulseTime * 2.8f);

        // Multi-stop plasma halo
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(
            cx, cy, maxR * 1.24f,
            new int[]{
                ThemePreset.withAlphaFloat(primary, Math.min(0.60f, 0.36f * glowMul * breathe)),
                ThemePreset.withAlphaFloat(secondary, Math.min(0.26f, 0.16f * glowMul)),
                ThemePreset.withAlphaFloat(accent, Math.min(0.10f, 0.06f * glowMul)),
                0x00000000
            },
            new float[]{0f, 0.40f, 0.72f, 1f},
            Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(cx, cy, maxR * 1.24f, paint);
        paint.setShader(null);

        // Outer battery arc with accent tip
        float batR = maxR * 1.04f;
        oval.set(cx - batR, cy - batR, cx + batR, cy + batR);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.6f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.18f));
        canvas.drawArc(oval, 130, 280, false, paint);
        int batColor = charging ? ok : (batteryPct <= 18 ? prefs.getAlertColor() : primary);
        float sweep = 280f * (batteryPct / 100f);
        paint.setColor(ThemePreset.withAlphaFloat(batColor, 0.92f));
        canvas.drawArc(oval, 130, sweep, false, paint);
        // Bright accent marker at charge tip
        double tipRad = Math.toRadians(130 + sweep);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        canvas.drawCircle(cx + (float) Math.cos(tipRad) * batR, cy + (float) Math.sin(tipRad) * batR, 2.8f * d, paint);

        if ("STARK_HELMET".equals(style)) {
            drawStarkHelmet(canvas, cx, cy, maxR * 0.94f, primary, secondary, accent, d, breathe);
        } else if ("QUANTUM_LATTICE".equals(style)) {
            drawQuantumLattice(canvas, cx, cy, maxR * 0.93f, primary, secondary, accent, d, breathe);
        } else if ("MARK_VI_TRI".equals(style)) {
            drawMarkVI(canvas, cx, cy, maxR * 0.90f, primary, secondary, accent, d, breathe);
        } else if ("MARK_I".equals(style)) {
            drawMarkI(canvas, cx, cy, maxR * 0.90f, primary, secondary, accent, d, breathe);
        } else if ("MARK_L_NANO".equals(style)) {
            drawMarkL(canvas, cx, cy, maxR * 0.90f, primary, secondary, accent, d, breathe);
        } else if ("ORBITAL".equals(style)) {
            drawOrbital(canvas, cx, cy, maxR * 0.90f, primary, secondary, accent, d, breathe);
        } else if ("MINIMAL_PULSE".equals(style)) {
            drawMinimal(canvas, cx, cy, maxR * 0.86f, primary, accent, d, breathe);
        } else {
            drawMarkVII(canvas, cx, cy, maxR * 0.92f, primary, secondary, accent, d, breathe);
        }

        // Core center readout
        if (!"MINIMAL_PULSE".equals(style)) {
            textPaint.setTypeface(prefs.getTypeface(true));
            textPaint.setTextSize(9.5f * d);
            textPaint.setColor(Color.WHITE);
            canvas.drawText(coreLabel, cx, cy + 2.2f * d, textPaint);
            textPaint.setTextSize(6.2f * d);
            textPaint.setColor(ThemePreset.withAlphaFloat(accent, 0.95f));
            canvas.drawText(charging ? "CHG" : "PWR", cx, cy + 10f * d, textPaint);
        }

        // Dual tap shockwaves
        if (shockwave > 0f) {
            float sr = maxR * (0.28f + shockwave * 0.98f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth((1f - shockwave) * 3.8f * d + 0.5f);
            paint.setColor(ThemePreset.withAlphaFloat(primary, (1f - shockwave) * 0.9f));
            canvas.drawCircle(cx, cy, sr, paint);
        }
        if (shockwave2 > 0f) {
            float sr = maxR * (0.22f + shockwave2 * 0.92f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth((1f - shockwave2) * 2.5f * d + 0.4f);
            paint.setColor(ThemePreset.withAlphaFloat(accent, (1f - shockwave2) * 0.8f));
            canvas.drawCircle(cx, cy, sr, paint);
        }

        if (active && (animMul > 0f || shockwave > 0f || shockwave2 != 0f)) {
            postInvalidateDelayed(20);
        }
    }

    private void drawStarkHelmet(Canvas canvas, float cx, float cy, float r, int primary, int secondary, int accent, float d, float breathe) {
        // 1. 72-tick vernier azimuth ring
        canvas.save();
        canvas.rotate(angle * 0.22f, cx, cy);
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 72; i++) {
            float a = (float) Math.toRadians(i * 5);
            boolean major = (i % 6 == 0);
            boolean cardinal = (i % 18 == 0);
            float r1 = r * (cardinal ? 0.82f : (major ? 0.88f : 0.92f));
            float r2 = r * 0.98f;
            paint.setStrokeWidth((cardinal ? 2.4f : (major ? 1.6f : 0.9f)) * d);
            paint.setColor(ThemePreset.withAlphaFloat(cardinal ? accent : (major ? primary : secondary), cardinal ? 0.95f : 0.5f));
            canvas.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                            cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, paint);
        }
        canvas.restore();

        // 2. Outer multi-color segmented armor blades
        canvas.save();
        canvas.rotate(-angle * 0.58f, cx, cy);
        float rA = r * 0.81f;
        oval.set(cx - rA, cy - rA, cx + rA, cy + rA);
        paint.setStrokeWidth(4.5f * d);
        for (int i = 0; i < 3; i++) {
            paint.setColor(ThemePreset.withAlphaFloat(i == 0 ? accent : primary, 0.82f));
            canvas.drawArc(oval, i * 120 + 8, 66, false, paint);
            paint.setColor(ThemePreset.withAlphaFloat(secondary, 0.7f));
            canvas.drawArc(oval, i * 120 + 82, 24, false, paint);
        }
        canvas.restore();

        // 3. Orbiting telemetry satellite nodes with vector connectors
        canvas.save();
        canvas.rotate(angle * 0.82f, cx, cy);
        float rSat = r * 0.66f;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI * 0.5;
            float sx = cx + (float) Math.cos(a) * rSat;
            float sy = cy + (float) Math.sin(a) * rSat;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f * d);
            paint.setColor(ThemePreset.withAlphaFloat(primary, 0.35f));
            canvas.drawLine(cx, cy, sx, sy, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(i == 0 ? accent : Color.WHITE);
            canvas.drawCircle(sx, sy, 2.8f * d, paint);
        }
        canvas.restore();

        // 4. Inner rotating segmented ring
        canvas.save();
        canvas.rotate(angle * 0.4f, cx, cy);
        float rCoil = r * 0.62f;
        oval.set(cx - rCoil, cy - rCoil, cx + rCoil, cy + rCoil);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(7f * d);
        for (int i = 0; i < 12; i++) {
            paint.setColor(ThemePreset.withAlphaFloat(i % 4 == 0 ? accent : secondary, 0.78f));
            canvas.drawArc(oval, i * 30 + 4, 18, false, paint);
        }
        canvas.restore();

        // 5. Crosshair pitch lines
        paint.setStrokeWidth(1.1f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.55f));
        canvas.drawLine(cx - r * 0.52f, cy, cx - r * 0.32f, cy, paint);
        canvas.drawLine(cx + r * 0.32f, cy, cx + r * 0.52f, cy, paint);
        canvas.drawLine(cx, cy - r * 0.52f, cx, cy - r * 0.32f, paint);
        canvas.drawLine(cx, cy + r * 0.32f, cx, cy + r * 0.52f, paint);

        // 6. Hexagon containment + plasma triangle core
        drawPolygon(canvas, cx, cy, r * 0.46f, 6, primary, 1.8f * d, 0.85f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.28f * breathe));
        canvas.drawCircle(cx, cy, r * 0.38f, paint);
        paint.setColor(ThemePreset.withAlphaFloat(secondary, 0.62f));
        canvas.drawCircle(cx, cy, r * 0.29f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f * d);
        paint.setColor(ThemePreset.withAlphaFloat(Color.WHITE, 0.78f * breathe));
        canvas.drawCircle(cx, cy, r * 0.29f, paint);
    }

    private void drawQuantumLattice(Canvas canvas, float cx, float cy, float r, int primary, int secondary, int accent, float d, float breathe) {
        // Intersecting dual counter-rotating octagons & hexagons
        canvas.save();
        canvas.rotate(angle * 0.35f, cx, cy);
        drawPolygon(canvas, cx, cy, r * 0.90f, 8, secondary, 2f * d, 0.78f);
        canvas.restore();

        canvas.save();
        canvas.rotate(-angle * 0.55f, cx, cy);
        drawPolygon(canvas, cx, cy, r * 0.74f, 6, primary, 2.4f * d, 0.90f);
        drawPolygon(canvas, cx, cy, r * 0.58f, 3, accent, 2f * d, 0.82f);
        canvas.restore();

        canvas.save();
        canvas.rotate(angle * 0.9f, cx, cy);
        drawPolygon(canvas, cx, cy, r * 0.58f, 3, primary, 1.8f * d, 0.75f);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0;
            float nx = cx + (float) Math.cos(a) * r * 0.74f;
            float ny = cy + (float) Math.sin(a) * r * 0.74f;
            paint.setColor(i % 2 == 0 ? accent : Color.WHITE);
            canvas.drawCircle(nx, ny, 3.2f * d, paint);
        }
        canvas.restore();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.85f * breathe));
        canvas.drawCircle(cx, cy, r * 0.25f, paint);
        paint.setColor(ThemePreset.withAlphaFloat(accent, 0.35f));
        canvas.drawCircle(cx, cy, r * 0.32f * breathe, paint);
    }

    private void drawMarkVII(Canvas canvas, float cx, float cy, float r, int primary, int secondary, int accent, float d, float breathe) {
        canvas.save();
        canvas.rotate(angle * 0.25f, cx, cy);
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 60; i++) {
            float a = (float) Math.toRadians(i * 6);
            boolean major = (i % 5 == 0);
            float r1 = r * (major ? 0.88f : 0.92f);
            float r2 = r * 0.98f;
            paint.setStrokeWidth(major ? 2f * d : 1f * d);
            paint.setColor(ThemePreset.withAlphaFloat(i % 15 == 0 ? accent : primary, major ? 0.85f : 0.35f));
            canvas.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                            cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, paint);
        }
        canvas.restore();

        canvas.save();
        canvas.rotate(-angle * 0.7f, cx, cy);
        float rSeg = r * 0.80f;
        oval.set(cx - rSeg, cy - rSeg, cx + rSeg, cy + rSeg);
        paint.setStrokeWidth(5f * d);
        for (int i = 0; i < 4; i++) {
            paint.setColor(ThemePreset.withAlphaFloat(i == 0 ? accent : primary, 0.82f));
            canvas.drawArc(oval, i * 90 + 10, 60, false, paint);
        }
        canvas.restore();

        canvas.save();
        canvas.rotate(angle * 0.45f, cx, cy);
        float rCoil = r * 0.63f;
        oval.set(cx - rCoil, cy - rCoil, cx + rCoil, cy + rCoil);
        paint.setStrokeWidth(8f * d);
        paint.setColor(ThemePreset.withAlphaFloat(secondary, 0.88f));
        for (int i = 0; i < 10; i++) canvas.drawArc(oval, i * 36 + 5, 22, false, paint);
        paint.setStrokeWidth(3f * d);
        paint.setColor(ThemePreset.withAlphaFloat(Color.WHITE, 0.65f * breathe));
        for (int i = 0; i < 10; i++) canvas.drawArc(oval, i * 36 + 8, 16, false, paint);
        canvas.restore();

        paint.setStrokeWidth(1.6f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.9f));
        canvas.drawCircle(cx, cy, r * 0.44f, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.35f * breathe));
        canvas.drawCircle(cx, cy, r * 0.36f, paint);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.92f));
        canvas.drawCircle(cx, cy, r * 0.27f, paint);
    }

    private void drawMarkVI(Canvas canvas, float cx, float cy, float r, int primary, int secondary, int accent, float d, float breathe) {
        canvas.save();
        canvas.rotate(angle * 0.6f, cx, cy);
        float ro = r * 0.94f;
        oval.set(cx - ro, cy - ro, cx + ro, cy + ro);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.6f * d);
        for (int i = 0; i < 3; i++) {
            paint.setColor(ThemePreset.withAlphaFloat(i == 0 ? accent : primary, 0.85f));
            canvas.drawArc(oval, i * 120 + 8, 92, false, paint);
        }
        canvas.restore();

        canvas.save();
        canvas.rotate(-angle * 0.9f, cx, cy);
        float rm = r * 0.78f;
        oval.set(cx - rm, cy - rm, cx + rm, cy + rm);
        paint.setStrokeWidth(1.6f * d);
        paint.setColor(ThemePreset.withAlphaFloat(secondary, 0.78f));
        for (int i = 0; i < 6; i++) canvas.drawArc(oval, i * 60 + 6, 40, false, paint);
        canvas.restore();

        drawTriangle(canvas, cx, cy + r * 0.06f, r * 0.68f, primary, secondary, d, breathe);
    }

    private void drawTriangle(Canvas canvas, float cx, float cy, float rad, int primary, int secondary, float d, float breathe) {
        triPath.reset();
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(90 + i * 120);
            float tx = cx + (float) Math.cos(a) * rad, ty = cy + (float) Math.sin(a) * rad;
            if (i == 0) triPath.moveTo(tx, ty); else triPath.lineTo(tx, ty);
        }
        triPath.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(secondary, 0.28f * breathe));
        canvas.drawPath(triPath, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4.2f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.95f));
        canvas.drawPath(triPath, paint);

        triPath.reset();
        float ir = rad * 0.62f;
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(90 + i * 120);
            float tx = cx + (float) Math.cos(a) * ir, ty = cy + (float) Math.sin(a) * ir;
            if (i == 0) triPath.moveTo(tx, ty); else triPath.lineTo(tx, ty);
        }
        triPath.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.68f * breathe));
        canvas.drawPath(triPath, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f * d);
        paint.setColor(Color.WHITE);
        canvas.drawPath(triPath, paint);
    }

    private void drawMarkI(Canvas canvas, float cx, float cy, float r, int primary, int secondary, int accent, float d, float breathe) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.28f));
        canvas.drawCircle(cx, cy, r * 0.85f, paint);

        canvas.save();
        canvas.rotate(angle * 0.2f, cx, cy);
        for (int i = 0; i < 10; i++) {
            canvas.save();
            canvas.rotate(i * 36f, cx, cy);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ThemePreset.withAlphaFloat(i % 5 == 0 ? accent : secondary, 0.92f));
            canvas.drawRect(cx - 5f * d, cy - r * 0.93f, cx + 5f * d, cy - r * 0.64f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * d);
            paint.setColor(Color.WHITE);
            canvas.drawRect(cx - 5f * d, cy - r * 0.93f, cx + 5f * d, cy - r * 0.64f, paint);
            canvas.restore();
        }
        canvas.restore();

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(9f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.88f * breathe));
        canvas.drawCircle(cx, cy, r * 0.56f, paint);
        paint.setStrokeWidth(3f * d);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, r * 0.56f, paint);
    }

    private void drawMarkL(Canvas canvas, float cx, float cy, float r, int primary, int secondary, int accent, float d, float breathe) {
        canvas.save();
        canvas.rotate(angle * 0.4f, cx, cy);
        drawPolygon(canvas, cx, cy, r * 0.88f, 6, primary, 2.2f * d, 0.72f);
        canvas.restore();

        canvas.save();
        canvas.rotate(-angle * 0.65f, cx, cy);
        drawPolygon(canvas, cx, cy, r * 0.70f, 6, secondary, 3.2f * d, 0.92f);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3.0 * i;
            float nx = cx + (float) Math.cos(a) * r * 0.70f;
            float ny = cy + (float) Math.sin(a) * r * 0.70f;
            paint.setColor(i % 2 == 0 ? accent : primary);
            canvas.drawCircle(nx, ny, 4f * d, paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(nx, ny, 1.8f * d, paint);
        }
        canvas.restore();

        paint.setStyle(Paint.Style.FILL);
        triPath.reset();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3.0 * i + Math.PI / 6.0;
            float hx = cx + (float) Math.cos(a) * r * 0.34f * breathe;
            float hy = cy + (float) Math.sin(a) * r * 0.34f * breathe;
            if (i == 0) triPath.moveTo(hx, hy); else triPath.lineTo(hx, hy);
        }
        triPath.close();
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.88f));
        canvas.drawPath(triPath, paint);
    }

    private void drawOrbital(Canvas canvas, float cx, float cy, float r, int primary, int secondary, int accent, float d, float breathe) {
        float[] tilts = { 0f, 58f, -58f };
        int[] cols = { primary, secondary, accent };
        for (int i = 0; i < tilts.length; i++) {
            canvas.save();
            canvas.rotate(tilts[i] + angle * (i == 0 ? 0.5f : (i == 1 ? -0.35f : 0.42f)), cx, cy);
            oval.set(cx - r * 0.90f, cy - r * 0.34f, cx + r * 0.90f, cy + r * 0.34f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f * d);
            paint.setColor(ThemePreset.withAlphaFloat(cols[i], 0.78f));
            canvas.drawOval(oval, paint);

            double satAngle = Math.toRadians(angle * (2.2f + i * 0.6f) + i * 120);
            float sx = cx + (float) Math.cos(satAngle) * r * 0.90f;
            float sy = cy + (float) Math.sin(satAngle) * r * 0.34f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(sx, sy, 3.8f * d, paint);
            paint.setColor(ThemePreset.withAlphaFloat(cols[i], 0.45f));
            canvas.drawCircle(sx, sy, 8.5f * d, paint);
            canvas.restore();
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.9f * breathe));
        canvas.drawCircle(cx, cy, r * 0.25f, paint);
    }

    private void drawMinimal(Canvas canvas, float cx, float cy, float r, int primary, int accent, float d, float breathe) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f * d);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.35f));
        canvas.drawCircle(cx, cy, r * 0.85f, paint);

        canvas.save();
        canvas.rotate(angle * 0.6f, cx, cy);
        float ra = r * 0.72f;
        oval.set(cx - ra, cy - ra, cx + ra, cy + ra);
        paint.setStrokeWidth(2.6f * d);
        paint.setColor(primary);
        canvas.drawArc(oval, 0, 95, false, paint);
        paint.setColor(accent);
        canvas.drawArc(oval, 180, 95, false, paint);
        canvas.restore();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ThemePreset.withAlphaFloat(primary, 0.8f * breathe));
        canvas.drawCircle(cx, cy, r * 0.14f, paint);
    }

    private void drawPolygon(Canvas canvas, float cx, float cy, float r, int sides, int color, float stroke, float alpha) {
        triPath.reset();
        for (int i = 0; i < sides; i++) {
            double a = (Math.PI * 2.0 * i) / sides;
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
            if (i == 0) triPath.moveTo(x, y); else triPath.lineTo(x, y);
        }
        triPath.close();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(ThemePreset.withAlphaFloat(color, alpha));
        canvas.drawPath(triPath, paint);
    }
}
