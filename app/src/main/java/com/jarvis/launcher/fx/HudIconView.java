package com.jarvis.launcher.fx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.ThemePreset;
import com.jarvis.launcher.data.AppEntry;

public class HudIconView extends View {
    private final LauncherPrefs prefs;
    private AppEntry entry;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF rect = new RectF();

    public HudIconView(Context context, LauncherPrefs prefs) {
        super(context);
        this.prefs = prefs;
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setApp(AppEntry entry) {
        this.entry = entry;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (entry == null) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        int primary = prefs.getPrimaryColor();
        int secondary = prefs.getSecondaryColor();
        String shape = prefs.getIconShape();
        String style = prefs.getIconStyle();

        float pad = 2f * d;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = Math.min(w, h) * 0.5f - pad;

        buildShapePath(shape, cx, cy, r);

        // Background plate
        paint.setStyle(Paint.Style.FILL);
        paint.setColor("OUTLINE_GLOW".equals(style)
            ? ThemePreset.withAlphaFloat(primary, 0.08f)
            : ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.72f));
        canvas.drawPath(clipPath, paint);

        if ("TEXT_ONLY".equals(style) || "OUTLINE_GLOW".equals(style) || entry.icon == null) {
            // Clean glowing futuristic monogram
            textPaint.setTypeface(prefs.getTypeface(true));
            textPaint.setTextSize(r * 0.76f);
            textPaint.setColor(primary);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float ty = cy - (fm.ascent + fm.descent) * 0.5f;
            canvas.drawText(entry.getInitials(), cx, ty, textPaint);
        } else {
            canvas.save();
            canvas.clipPath(clipPath);
            float inset = r * 0.24f;
            int left = Math.round(cx - r + inset);
            int top = Math.round(cy - r + inset);
            int right = Math.round(cx + r - inset);
            int bottom = Math.round(cy + r - inset);
            Drawable icon = entry.icon.mutate();
            icon.setBounds(left, top, right, bottom);
            if ("HUD_TINTED".equals(style)) {
                // Luminance-preserving holographic neon tint in the active HUD color
                int tint = ThemePreset.blend(primary, 0xFFFFFFFF, 0.20f);
                float tr = ((tint >> 16) & 0xFF) / 255f;
                float tg = ((tint >> 8) & 0xFF) / 255f;
                float tb = (tint & 0xFF) / 255f;
                ColorMatrix cm = new ColorMatrix(new float[]{
                    0.299f * tr, 0.587f * tr, 0.114f * tr, 0f, 18f * tr,
                    0.299f * tg, 0.587f * tg, 0.114f * tg, 0f, 18f * tg,
                    0.299f * tb, 0.587f * tb, 0.114f * tb, 0f, 18f * tb,
                    0f, 0f, 0f, 1f, 0f
                });
                ColorFilter prev = icon.getColorFilter();
                icon.setColorFilter(new ColorMatrixColorFilter(cm));
                icon.draw(canvas);
                icon.setColorFilter(prev);
            } else {
                icon.setColorFilter(null);
                icon.draw(canvas);
            }
            canvas.restore();
        }

        // Crisp neon border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(("OUTLINE_GLOW".equals(style) ? 2.0f : 1.4f) * d);
        paint.setColor(ThemePreset.withAlphaFloat(entry.isFavorite ? primary : secondary, 0.85f));
        canvas.drawPath(clipPath, paint);
    }

    private void buildShapePath(String shape, float cx, float cy, float r) {
        clipPath.reset();
        if ("CIRCLE".equals(shape)) {
            clipPath.addCircle(cx, cy, r, Path.Direction.CW);
        } else if ("SQUIRCLE".equals(shape)) {
            rect.set(cx - r, cy - r, cx + r, cy + r);
            float rad = r * 0.52f;
            clipPath.addRoundRect(rect, rad, rad, Path.Direction.CW);
        } else if ("DIAMOND".equals(shape)) {
            clipPath.moveTo(cx, cy - r);
            clipPath.lineTo(cx + r, cy);
            clipPath.lineTo(cx, cy + r);
            clipPath.lineTo(cx - r, cy);
            clipPath.close();
        } else if ("SQUARE".equals(shape)) {
            float cut = r * 0.28f;
            clipPath.moveTo(cx - r + cut, cy - r);
            clipPath.lineTo(cx + r - cut, cy - r);
            clipPath.lineTo(cx + r, cy - r + cut);
            clipPath.lineTo(cx + r, cy + r - cut);
            clipPath.lineTo(cx + r - cut, cy + r);
            clipPath.lineTo(cx - r + cut, cy + r);
            clipPath.lineTo(cx - r, cy + r - cut);
            clipPath.lineTo(cx - r, cy - r + cut);
            clipPath.close();
        } else {
            // HEXAGON default
            for (int i = 0; i < 6; i++) {
                double a = Math.PI / 3.0 * i - Math.PI / 2.0;
                float x = cx + (float) Math.cos(a) * r;
                float y = cy + (float) Math.sin(a) * r;
                if (i == 0) clipPath.moveTo(x, y);
                else clipPath.lineTo(x, y);
            }
            clipPath.close();
        }
    }
}
