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
 * Fifth wellness page: a random Huberman Lab podcast episode (official channel @hubermanlab), played
 * in the YouTube app with the user's own account. No API key, nothing is downloaded.
 *
 * - Episode list: built-in start list (res/raw/huberman_seed.txt, made on the Mac with
 *   tools/huberman-seed.sh) plus new uploads that the TV finds itself in the channel's public feed,
 *   at most every 12 hours, triggered by the minute tick. A new video's length is read from its
 *   watch page; only videos of 30 minutes or more are chosen (no shorts, clips, trailers, ads).
 * - Chosen episodes are remembered (prefs), so nothing repeats until every episode has run once.
 * - Back while such an episode runs in YouTube returns to the start page (HomeKeyService).
 * The list file in the app's private folder is a few KB.
 */
final class Huberman {
    static final String TAG = "SmartComfortHuberman";
    static final String CHANNEL_ID = "UC2D2CMWXMOVWx7giW1n3LIg";
    static final String FEED = "https://www.youtube.com/feeds/videos.xml?channel_id=" + CHANNEL_ID;
    static final long REFRESH_MS = 12 * 3600_000L, RETRY_MS = 30 * 60_000L;
    /** New videos looked up per refresh (each watch page is about 2 MB). */
    static final int MAX_LOOKUPS = 5;
    /** Back goes to the start page for this long after the episode's own length. */
    static final long SESSION_EXTRA_MS = 30 * 60_000L;

    private static final Object LOCK = new Object();
    private static volatile boolean refreshing;
    /** Elapsed-realtime end of the current Huberman session in YouTube; 0 = none. */
    private static volatile long sessionUntil;

    private Huberman() { }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("huberman", Context.MODE_PRIVATE);
    }

    private static File listFile(Context c) { return new File(c.getFilesDir(), "huberman.tsv"); }

    /** Saved list merged with the built-in start list (a newer app version may bring more). */
    static Map<String, Integer> load(Context c) {
        synchronized (LOCK) {
            Map<String, Integer> m = HubermanList.parse(read(c.getResources().openRawResource(R.raw.huberman_seed)));
            try {
                File f = listFile(c);
                if (f.isFile()) m.putAll(HubermanList.parse(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8)));
            } catch (Exception e) { Log.w(TAG, "Liste lesen", e); }
            return m;
        }
    }

    private static void save(Context c, Map<String, Integer> m) {
        synchronized (LOCK) {
            File f = listFile(c), tmp = new File(f.getPath() + ".tmp");
            try (FileOutputStream o = new FileOutputStream(tmp)) {
                o.write(HubermanList.format(m).getBytes(StandardCharsets.UTF_8));
                o.getFD().sync();
            } catch (Exception e) { Log.w(TAG, "Liste speichern", e); return; }
            if (!tmp.renameTo(f)) Log.w(TAG, "Liste umbenennen fehlgeschlagen");
        }
    }

    static int count(Context c) { return HubermanList.eligibleCount(load(c)); }

    /** Picks a random episode not seen before and opens it in YouTube. False if YouTube or the list is missing. */
    static boolean open(Context c) {
        SharedPreferences p = prefs(c);
        Set<String> played = new HashSet<>(p.getStringSet("played", new HashSet<>()));
        String last = p.getString("last", null);
        Map<String, Integer> m = load(c);
        String id = HubermanList.pick(m, played, last, new SecureRandom());
        if (id == null) return false;
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + id))
                .setPackage(HomeActivity.YOUTUBE);
        Log.i(TAG, "Folge " + id + " (" + m.get(id) / 60 + " min), schon gesehen " + played.size() + " von " + HubermanList.eligibleCount(m));
        if (!Launch.start(c, i)) return false;
        p.edit().putStringSet("played", played).putString("last", id).apply();
        sessionUntil = SystemClock.elapsedRealtime() + m.get(id) * 1000L + SESSION_EXTRA_MS;
        refreshIfDue(c);
        return true;
    }

    /** True while an episode started from the tile may still be running in YouTube. */
    static boolean inSession() { return sessionUntil != 0 && SystemClock.elapsedRealtime() < sessionUntil; }

    static void endSession() { sessionUntil = 0; }

    /** Looks for new uploads in the channel feed, at most every 12 hours, on a background thread. */
    static void refreshIfDue(Context c) {
        SharedPreferences p = prefs(c);
        long last = p.getLong("lastCheck", 0), tried = p.getLong("lastTry", 0), now = System.currentTimeMillis();
        if (refreshing || (now - last < REFRESH_MS && now >= last)) return;
        if (now - tried < RETRY_MS && now >= tried) return; // offline or YouTube unreachable: not every minute
        p.edit().putLong("lastTry", now).apply();
        refreshing = true;
        Context app = c.getApplicationContext();
        new Thread(() -> {
            try { refresh(app); } catch (Exception e) { Log.w(TAG, "Aktualisierung", e); }
            finally { refreshing = false; }
        }, "huberman-refresh").start();
    }

    private static void refresh(Context c) throws Exception {
        String xml = get(FEED);
        Map<String, Integer> m = load(c);
        List<String> fresh = HubermanList.newFromFeed(xml, m.keySet());
        int added = 0, checked = 0;
        for (String id : fresh) {
            if (checked++ >= MAX_LOOKUPS) break;
            int s;
            try { s = HubermanList.lengthFromWatchPage(get("https://www.youtube.com/watch?v=" + id)); }
            catch (Exception e) { Log.w(TAG, "Länge " + id, e); continue; }
            if (s <= 0) continue; // live, upcoming or not readable: try again next time
            m.put(id, s);
            if (HubermanList.eligible(s)) added++;
            Log.i(TAG, "Neu im Kanal: " + id + " " + s / 60 + " min" + (HubermanList.eligible(s) ? "" : " (zu kurz, übersprungen)"));
        }
        if (checked > 0) save(c, m);
        boolean complete = checked <= MAX_LOOKUPS;
        // Only mark as done when every new video was looked at; otherwise continue at the next tick.
        if (complete) prefs(c).edit().putLong("lastCheck", System.currentTimeMillis()).apply();
        Controller.log(c, "Huberman Lab: " + added + " neue Folgen, " + HubermanList.eligibleCount(m) + " insgesamt");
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
