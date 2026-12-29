package com.jarvis.launcher.fx;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import com.jarvis.launcher.core.ThemePreset;

public class HudFrameDrawable extends Drawable {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bracketPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int fillColor;
    private final int borderColor;
    private final int accentColor;
    private final float cut;
    private final float bracketLen;
    private final boolean drawBrackets;
    private final Path path = new Path();
    private int lastH = -1;

    public HudFrameDrawable(int fillColor, int borderColor, float strokePx, float cutPx, boolean drawBrackets) {
        this(fillColor, borderColor, borderColor, strokePx, cutPx, drawBrackets);
    }

    public HudFrameDrawable(int fillColor, int borderColor, int accentColor, float strokePx, float cutPx, boolean drawBrackets) {
        this.fillColor = fillColor;
        this.borderColor = borderColor;
        this.accentColor = accentColor;
        this.cut = cutPx;
        this.bracketLen = Math.max(cutPx * 1.5f, 18f);
        this.drawBrackets = drawBrackets;

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(fillColor);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokePx);
        borderPaint.setColor(ThemePreset.withAlphaFloat(borderColor, 0.52f));

        bracketPaint.setStyle(Paint.Style.STROKE);
        bracketPaint.setStrokeWidth(strokePx * 1.75f);
        bracketPaint.setColor(borderColor);

        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(accentColor);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect r = getBounds();
        if (r.isEmpty()) return;
        float pad = borderPaint.getStrokeWidth();
        float l = r.left + pad;
        float t = r.top + pad;
        float ri = r.right - pad;
        float b = r.bottom - pad;
        float c = Math.min(cut, Math.min((ri - l) * 0.25f, (b - t) * 0.25f));

        path.reset();
        path.moveTo(l + c, t);
        path.lineTo(ri - c, t);
        path.lineTo(ri, t + c);
        path.lineTo(ri, b - c);
        path.lineTo(ri - c, b);
        path.lineTo(l + c, b);
        path.lineTo(l, b - c);
        path.lineTo(l, t + c);
        path.close();

        if (r.height() != lastH) {
            lastH = r.height();
            fillPaint.setShader(new LinearGradient(
                0, t, 0, b,
                ThemePreset.blend(fillColor, ThemePreset.withAlphaFloat(borderColor, 0.20f), 0.35f),
                fillColor,
                Shader.TileMode.CLAMP
            ));
        }
        canvas.drawPath(path, fillPaint);
        canvas.drawPath(path, borderPaint);

        if (drawBrackets) {
            float bl = Math.min(bracketLen, Math.min(ri - l, b - t) * 0.30f);
            // Top-left primary bracket
            canvas.drawLine(l, t + c, l + c, t, bracketPaint);
            canvas.drawLine(l + c, t, l + bl, t, bracketPaint);
            // Bottom-right primary bracket
            canvas.drawLine(ri, b - c, ri - c, b, bracketPaint);
            canvas.drawLine(ri - c, b, ri - bl, b, bracketPaint);
            // Secondary subtle edge ticks
            float sm = bl * 0.55f;
            canvas.drawLine(ri - sm, t, ri - c, t, bracketPaint);
            canvas.drawLine(l + sm, b, l + c, b, bracketPaint);
            // Accent micro indicator bar on top-right
            float notch = Math.min(10f, bl * 0.45f);
            canvas.drawRect(ri - c - notch - 4f, t - pad * 0.4f, ri - c - 4f, t + pad * 1.4f, accentPaint);
        }
    }

    @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); borderPaint.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter colorFilter) { fillPaint.setColorFilter(colorFilter); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
