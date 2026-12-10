package de.smartcomfort.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.util.Log;

import java.io.File;
import java.time.LocalTime;

/**
 * Wellness carousel data: four videos stored on the TV itself, played by WellnessPlayerActivity without
 * internet, and two pages that open a random YouTube video: Huberman Lab and kmL (Shuffle).
 * Default by time of day: 07–18 Uhr Stretching, otherwise Meditation.
 *
 * The files lie in the app's own folder on the internal storage, one per category:
 * Android/data/de.smartcomfort.app/files/wellness/{stretching,meditation,nsdr,breathing}.mp4
 * Replacing a file (tools/wellness-video.sh) is enough to change a video; no reinstall needed.
 */
final class Wellness {
    static final String TAG = "SmartComfortWellness";
    /** COUNT = local videos; HUBERMAN and KML are carousel pages 5 and 6 (random YouTube video, see Shuffle). */
    static final int STRETCHING = 0, MEDITATION = 1, NSDR = 2, BREATHING = 3, COUNT = 4, HUBERMAN = 4, KML = 5, PAGES = 6;
    static final String[] FILE = {"stretching.mp4", "meditation.mp4", "nsdr.mp4", "breathing.mp4"};
    static final String[] TITLE = {"Stretching", "Meditation", "NSDR", "Breathing", "Huberman Lab", "kmL"};
    static final String[] SUBTITLE = {"SANFT IN BEWEGUNG", "ZUR RUHE KOMMEN", "TIEFE ERHOLUNG", "GEFÜHRTE ATMUNG", "ZUFÄLLIGE PODCAST-FOLGE", "MUSIC SETS"};

    // Stretching: muted sage. Meditation: midnight blue. NSDR: warm dusk bronze. Breathing: clear petrol.
    // Huberman Lab: near-black graphite with a cool silver light. kmL: deep wine red with a warm rose-gold light.
    static final int[] TOP = {Color.rgb(82, 100, 84), Color.rgb(20, 40, 76), Color.rgb(98, 68, 50), Color.rgb(24, 82, 88), Color.rgb(40, 42, 48), Color.rgb(92, 26, 38)};
    static final int[] BOTTOM = {Color.rgb(38, 47, 40), Color.rgb(7, 15, 32), Color.rgb(36, 23, 18), Color.rgb(8, 30, 35), Color.rgb(9, 10, 12), Color.rgb(26, 7, 11)};
    static final int[] GLOW = {Color.argb(70, 214, 226, 196), Color.argb(76, 110, 160, 225),
            Color.argb(72, 240, 190, 140), Color.argb(70, 130, 220, 215), Color.argb(58, 200, 208, 222),
            Color.argb(70, 236, 150, 130)};
    static final int[] TITLE_COLOR = {Color.rgb(226, 232, 214), Color.rgb(224, 232, 246), Color.rgb(244, 230, 214), Color.rgb(220, 240, 238), Color.rgb(238, 236, 230), Color.rgb(248, 232, 226)};
    static final int[] ACCENT = {Color.rgb(196, 214, 182), Color.rgb(150, 182, 230), Color.rgb(228, 186, 146), Color.rgb(146, 210, 206), Color.rgb(184, 192, 206), Color.rgb(232, 176, 150)};

    private Wellness() { }

    static int byTime(LocalTime t) {
        return !t.isBefore(LocalTime.of(7, 0)) && t.isBefore(LocalTime.of(18, 0)) ? STRETCHING : MEDITATION;
    }

    /** The video of a category, or null if it is not on the TV. Creates the folder on first use. */
    static File file(Context c, int which) {
        File dir = c.getExternalFilesDir("wellness");
        if (dir == null) return null;
        File f = new File(dir, FILE[which]);
        return f.isFile() && f.canRead() && f.length() > 0 ? f : null;
    }

    static int available(Context c) {
        int n = 0;
        for (int i = 0; i < COUNT; i++) if (file(c, i) != null) n++;
        return n;
    }

    /** Full-screen playback; false if the video is missing. */
    static boolean open(Context c, int which) {
        File f = file(c, which);
        Log.i(TAG, TITLE[which] + " öffnen: " + f);
        return f != null && Launch.start(c, new Intent(c, WellnessPlayerActivity.class)
                .putExtra(WellnessPlayerActivity.EXTRA_WHICH, which));
    }

    /** Thin circle with a small play triangle, drawn in one colour. */
    static final class PlayGlyph extends Drawable {
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path tri = new Path();
        private boolean pause;

        PlayGlyph(int color, float strokePx) {
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(strokePx);
            ring.setColor(color);
            fill.setColor(color);
        }

        /** Two bars instead of the triangle. */
        void setPause(boolean p) { if (p != pause) { pause = p; invalidateSelf(); } }

        @Override public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height(), r = Math.min(w, h) / 2f - ring.getStrokeWidth();
            float cx = getBounds().left + w / 2f, cy = getBounds().top + h / 2f;
            c.drawCircle(cx, cy, r, ring);
            float s = r * 0.42f;
            if (pause) {
                float b = s * 0.36f;
                c.drawRect(cx - s * 0.7f, cy - s, cx - s * 0.7f + b, cy + s, fill);
                c.drawRect(cx + s * 0.7f - b, cy - s, cx + s * 0.7f, cy + s, fill);
                return;
            }
            tri.rewind();
            tri.moveTo(cx - s * 0.55f, cy - s);
            tri.lineTo(cx + s, cy);
            tri.lineTo(cx - s * 0.55f, cy + s);
            tri.close();
            c.drawPath(tri, fill);
        }

        @Override public void setAlpha(int a) { ring.setAlpha(a); fill.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { ring.setColorFilter(f); fill.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** One fine light line drawing per category: flowing arcs, lotus, crescent moon, breath circles, shuffle, sound waves. */
    static final class Motif extends Drawable {
        private final int which;
        private final float stroke;
        private final int color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Motif(int which, int color, float strokePx) {
            this.which = which;
            this.color = color;
            this.stroke = strokePx;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        /** Soft glow under a thin line, like the light trails of the start page. */
        private void line(Canvas c, Path path, float strength) {
            p.setColor(color);
            p.setStrokeWidth(stroke * 5);
            p.setAlpha(Math.round(14 * strength));
            c.drawPath(path, p);
            p.setStrokeWidth(stroke);
            p.setAlpha(Math.round(66 * strength));
            c.drawPath(path, p);
        }

        @Override public void draw(Canvas c) {
            float s = getBounds().width();
            c.save();
            c.translate(getBounds().left, getBounds().top);
            Path q = new Path();
            switch (which) {
                case STRETCHING:
                    for (int i = 0; i < 4; i++) {
                        q.rewind();
                        float o = i * 0.09f * s;
                        q.moveTo(0.08f * s + o, 0.92f * s);
                        q.cubicTo(0.20f * s + o, 0.45f * s, 0.50f * s + o * 0.6f, 0.62f * s, 0.66f * s + o, 0.10f * s);
                        line(c, q, 1f - i * 0.2f);
                    }
                    break;
                case MEDITATION:
                    for (int i = -2; i <= 2; i++) {
                        c.save();
                        c.rotate(i * 30f, 0.5f * s, 0.80f * s);
                        q.rewind();
                        q.moveTo(0.5f * s, 0.80f * s);
                        q.cubicTo(0.32f * s, 0.58f * s, 0.38f * s, 0.34f * s, 0.5f * s, 0.20f * s);
                        q.cubicTo(0.62f * s, 0.34f * s, 0.68f * s, 0.58f * s, 0.5f * s, 0.80f * s);
                        line(c, q, 1f - Math.abs(i) * 0.22f);
                        c.restore();
                    }
                    break;
                case NSDR: {
                    Path cut = new Path();
                    q.addCircle(0.52f * s, 0.50f * s, 0.34f * s, Path.Direction.CW);
                    cut.addCircle(0.68f * s, 0.40f * s, 0.29f * s, Path.Direction.CW);
                    q.op(cut, Path.Op.DIFFERENCE);
                    line(c, q, 1f);
                    break;
                }
                case HUBERMAN:
                    // Shuffle: two crossing curves, each ending in a small open arrowhead.
                    for (int i = 0; i < 2; i++) {
                        float y0 = (i == 0 ? 0.32f : 0.68f) * s, y1 = (i == 0 ? 0.68f : 0.32f) * s;
                        q.rewind();
                        q.moveTo(0.14f * s, y0);
                        q.cubicTo(0.46f * s, y0, 0.50f * s, y1, 0.82f * s, y1);
                        q.moveTo(0.72f * s, y1 - 0.09f * s);
                        q.lineTo(0.84f * s, y1);
                        q.lineTo(0.72f * s, y1 + 0.09f * s);
                        line(c, q, i == 0 ? 1f : 0.8f);
                    }
                    break;
                case KML:
                    // Sound waves: three soft sine lines that grow towards the middle and fade out at the ends.
                    for (int i = 0; i < 3; i++) {
                        q.rewind();
                        float amp = (0.22f - i * 0.06f) * s, phase = i * 0.9f;
                        for (int k = 0; k <= 48; k++) {
                            float x = 0.06f * s + k * (0.88f * s / 48f), t = k / 48f;
                            float env = (float) Math.sin(Math.PI * t);
                            float y = 0.5f * s + amp * env * (float) Math.sin(t * 4 * Math.PI + phase);
                            if (k == 0) q.moveTo(x, y); else q.lineTo(x, y);
                        }
                        line(c, q, 1f - i * 0.25f);
                    }
                    break;
                default:
                    for (int i = 0; i < 4; i++) {
                        q.rewind();
                        q.addCircle(0.5f * s, 0.5f * s, (0.12f + i * 0.11f) * s, Path.Direction.CW);
                        line(c, q, 1f - i * 0.2f);
                    }
            }
            c.restore();
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
