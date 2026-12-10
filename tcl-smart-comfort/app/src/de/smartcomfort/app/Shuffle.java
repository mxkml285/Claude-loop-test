package de.smartcomfort.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Random YouTube video from one channel, played in the YouTube app with the user's own account
 * (wellness carousel pages "Huberman Lab" and "kmL"). No API key, nothing is downloaded.
 *
 * - Video list: built-in start list (res/raw/*_seed.txt, made on the Mac with tools/youtube-seed.sh)
 *   plus new uploads the TV finds itself in the channel's public feed, at most every 12 hours,
 *   triggered by the minute tick. A new video's length is read from its watch page; only videos of
 *   the channel's minimum length are chosen (no shorts, clips, trailers, ads).
 * - Chosen videos are remembered (prefs), so nothing repeats until every video has run once.
 * - Back while such a video runs in YouTube returns to the start page (HomeKeyService).
 * Each list file in the app's private folder is a few KB.
 */
final class Shuffle {
    static final String TAG = "SmartComfortShuffle";
    static final Shuffle HUBERMAN = new Shuffle("huberman", "UC2D2CMWXMOVWx7giW1n3LIg", R.raw.huberman_seed, 30 * 60);
    /** The user's own DJ channel @djkml285: full sets only. */
    static final Shuffle KML = new Shuffle("kml", "UC10PBQ-OMXPu_zobCzeQxog", R.raw.kml_seed, 20 * 60);
    static final Shuffle[] ALL = {HUBERMAN, KML};

    static final long REFRESH_MS = 12 * 3600_000L, RETRY_MS = 30 * 60_000L;
    /** New videos looked up per refresh (each watch page is about 2 MB). */
    static final int MAX_LOOKUPS = 5;
    /** Back goes to the start page for this long after the video's own length. */
    static final long SESSION_EXTRA_MS = 30 * 60_000L;

    /** Elapsed-realtime end of the current session in YouTube; 0 = none. Shared by all channels. */
    private static volatile long sessionUntil;

    final String name, feed;
    final int seed, minSeconds;
    private final Object lock = new Object();
    private volatile boolean refreshing;

    private Shuffle(String name, String channelId, int seed, int minSeconds) {
        this.name = name;
        this.feed = "https://www.youtube.com/feeds/videos.xml?channel_id=" + channelId;
        this.seed = seed;
        this.minSeconds = minSeconds;
    }

    SharedPreferences prefs(Context c) { return c.getSharedPreferences(name, Context.MODE_PRIVATE); }

    private File listFile(Context c) { return new File(c.getFilesDir(), name + ".tsv"); }

    /** Saved list merged with the built-in start list (a newer app version may bring more). */
    Map<String, Integer> load(Context c) {
        synchronized (lock) {
            Map<String, Integer> m = ShuffleList.parse(read(c.getResources().openRawResource(seed)));
            try {
                File f = listFile(c);
                if (f.isFile()) m.putAll(ShuffleList.parse(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8)));
            } catch (Exception e) { Log.w(TAG, name + ": Liste lesen", e); }
            return m;
        }
    }

    private void save(Context c, Map<String, Integer> m) {
        synchronized (lock) {
            File f = listFile(c), tmp = new File(f.getPath() + ".tmp");
            try (FileOutputStream o = new FileOutputStream(tmp)) {
                o.write(ShuffleList.format(m).getBytes(StandardCharsets.UTF_8));
                o.getFD().sync();
            } catch (Exception e) { Log.w(TAG, name + ": Liste speichern", e); return; }
            if (!tmp.renameTo(f)) Log.w(TAG, name + ": Liste umbenennen fehlgeschlagen");
        }
    }

    /** Picks a random video not seen before and opens it in YouTube. False if YouTube or the list is missing. */
    boolean open(Context c) {
        SharedPreferences p = prefs(c);
        Set<String> played = new HashSet<>(p.getStringSet("played", new HashSet<>()));
        String last = p.getString("last", null);
        Map<String, Integer> m = load(c);
        String id = ShuffleList.pick(m, played, last, minSeconds, new SecureRandom());
        if (id == null) return false;
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + id))
                .setPackage(HomeActivity.YOUTUBE);
        Log.i(TAG, name + ": " + id + " (" + m.get(id) / 60 + " min), schon gesehen " + played.size()
                + " von " + ShuffleList.eligibleCount(m, minSeconds));
        if (!Launch.start(c, i)) return false;
        p.edit().putStringSet("played", played).putString("last", id).apply();
        sessionUntil = SystemClock.elapsedRealtime() + m.get(id) * 1000L + SESSION_EXTRA_MS;
        refreshIfDue(c);
        return true;
    }

    /** True while a video started from the carousel may still be running in YouTube. */
    static boolean inSession() { return sessionUntil != 0 && SystemClock.elapsedRealtime() < sessionUntil; }

    static void endSession() { sessionUntil = 0; }

    static void refreshAllIfDue(Context c) { for (Shuffle s : ALL) s.refreshIfDue(c); }

    /** Looks for new uploads in the channel feed, at most every 12 hours, on a background thread. */
    void refreshIfDue(Context c) {
        SharedPreferences p = prefs(c);
        long last = p.getLong("lastCheck", 0), tried = p.getLong("lastTry", 0), now = System.currentTimeMillis();
        if (refreshing || (now - last < REFRESH_MS && now >= last)) return;
        if (now - tried < RETRY_MS && now >= tried) return; // offline or YouTube unreachable: not every minute
        p.edit().putLong("lastTry", now).apply();
        refreshing = true;
        Context app = c.getApplicationContext();
        new Thread(() -> {
            try { refresh(app); } catch (Exception e) { Log.w(TAG, name + ": Aktualisierung", e); }
            finally { refreshing = false; }
        }, name + "-refresh").start();
    }

    private void refresh(Context c) throws Exception {
        String xml = get(feed);
        Map<String, Integer> m = load(c);
        List<String> fresh = ShuffleList.newFromFeed(xml, m.keySet());
        int added = 0, checked = 0;
        for (String id : fresh) {
            if (checked++ >= MAX_LOOKUPS) break;
            int s;
            try { s = ShuffleList.lengthFromWatchPage(get("https://www.youtube.com/watch?v=" + id)); }
            catch (Exception e) { Log.w(TAG, name + ": Länge " + id, e); continue; }
            if (s <= 0) continue; // live, upcoming or not readable: try again next time
            m.put(id, s);
            boolean ok = s >= minSeconds;
            if (ok) added++;
            Log.i(TAG, name + ": neu im Kanal " + id + " " + s / 60 + " min" + (ok ? "" : " (zu kurz, übersprungen)"));
        }
        if (checked > 0) save(c, m);
        // Only mark as done when every new video was looked at; otherwise continue at the next tick.
        if (checked <= MAX_LOOKUPS) prefs(c).edit().putLong("lastCheck", System.currentTimeMillis()).apply();
        Controller.log(c, name + ": " + added + " neue Videos, " + ShuffleList.eligibleCount(m, minSeconds) + " insgesamt");
    }

    private static String get(String url) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15_000);
        h.setReadTimeout(20_000);
        h.setRequestProperty("Accept-Language", "en");
        h.setRequestProperty("User-Agent", "Mozilla/5.0");
        try {
            if (h.getResponseCode() != 200) throw new Exception("HTTP " + h.getResponseCode() + " " + url);
            return read(h.getInputStream());
        } finally { h.disconnect(); }
    }

    private static String read(InputStream in) {
        try (InputStream i = in) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            for (int n; (n = i.read(buf)) > 0; ) b.write(buf, 0, n);
            return b.toString("UTF-8");
        } catch (Exception e) {
            Log.w(TAG, "lesen", e);
            return "";
        }
    }
}
