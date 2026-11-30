package de.smartcomfort.app;

import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;

import java.time.LocalTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wellness carousel data: two YouTube links (Stretching, Meditation), chosen by time of day
 * (07–18 Uhr Stretching, otherwise Meditation), changeable in the Control Center.
 *
 * Opening: the official YouTube embedded (IFrame) player in WellnessPlayerActivity, full screen; if it
 * cannot play the video (embedding blocked, no network, error), the same video opens in the YouTube app.
 * Without a stored link, the YouTube app opens with a search for the topic.
 */
final class Wellness {
    static final String TAG = "SmartComfortWellness";
    static final int STRETCHING = 0, MEDITATION = 1;
    static final String[] TITLE = {"Stretching", "Meditation"};
    static final String[] KEY = {"wellStretching", "wellMeditation"};
    static final String[] SEARCH = {"Stretching Routine", "Meditation geführt"};
    /** Used until a link is saved in the Control Center (both chosen by the user). */
    static final String[] DEFAULT = {"https://youtu.be/g_tea8ZNk5A", "https://youtu.be/eWvxIe1mmS8"};

    private Wellness() { }

    static int byTime(LocalTime t) {
        return !t.isBefore(LocalTime.of(7, 0)) && t.isBefore(LocalTime.of(18, 0)) ? STRETCHING : MEDITATION;
    }

    static SharedPreferences prefs(Context c) { return Controller.prefs(c); }

    static String link(Context c, int which) { return prefs(c).getString(KEY[which], DEFAULT[which]); }

    static void setLink(Context c, int which, String url) {
        prefs(c).edit().putString(KEY[which], url == null ? "" : url.trim()).apply();
    }

    private static final Pattern ID = Pattern.compile(
            "(?:v=|youtu\\.be/|/shorts/|/embed/|/live/|/v/)([A-Za-z0-9_-]{11})");

    /** The 11-character video id from any usual YouTube link, or a bare id; null if none. */
    static String videoId(String url) {
        if (url == null) return null;
        url = url.trim();
        if (url.matches("[A-Za-z0-9_-]{11}")) return url;
        Matcher m = ID.matcher(url);
        return m.find() ? m.group(1) : null;
    }

    static void open(Context c, int which) {
        String id = videoId(link(c, which));
        Log.i(TAG, TITLE[which] + " öffnen, Video " + id);
        if (id != null) {
            Launch.start(c, new Intent(c, WellnessPlayerActivity.class)
                    .putExtra(WellnessPlayerActivity.EXTRA_ID, id)
                    .putExtra(WellnessPlayerActivity.EXTRA_TITLE, TITLE[which]));
        } else {
            Intent s = new Intent(Intent.ACTION_SEARCH).setPackage(HomeActivity.YOUTUBE)
                    .putExtra(SearchManager.QUERY, SEARCH[which]);
            if (!Launch.start(c, s)) Launch.app(c, HomeActivity.YOUTUBE);
        }
    }

    /** Same video in the YouTube app (fallback of the embedded player). */
    static boolean openInYouTubeApp(Context c, String id) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + id))
                .setPackage(HomeActivity.YOUTUBE);
        return Launch.start(c, i);
    }

    /** Thin circle with a small play triangle, drawn in one colour. */
    static final class PlayGlyph extends Drawable {
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path tri = new Path();

        PlayGlyph(int color, float strokePx) {
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(strokePx);
            ring.setColor(color);
            fill.setColor(color);
        }

        @Override public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height(), r = Math.min(w, h) / 2f - ring.getStrokeWidth();
            float cx = getBounds().left + w / 2f, cy = getBounds().top + h / 2f;
            c.drawCircle(cx, cy, r, ring);
            float s = r * 0.42f;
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
}
