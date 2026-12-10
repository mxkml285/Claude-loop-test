package de.smartcomfort.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plain-Java logic of the Huberman Lab tile (tested on the Mac by HubermanListTest):
 * the episode list, reading the channel feed and a watch page, and the random choice without repeats.
 *
 * List format, one line per video: "id<TAB>seconds". Videos shorter than 30 minutes stay in the list
 * as known, so they are not looked up again, but are never chosen.
 */
final class HubermanList {
    static final int MIN_SECONDS = 30 * 60;
    private static final Pattern ENTRY = Pattern.compile("<entry>(.*?)</entry>", Pattern.DOTALL);
    private static final Pattern ID = Pattern.compile("<yt:videoId>([A-Za-z0-9_-]{11})</yt:videoId>");
    private static final Pattern LINK = Pattern.compile("<link rel=\"alternate\" href=\"([^\"]+)\"");
    private static final Pattern TITLE = Pattern.compile("<title>([^<]*)</title>");
    private static final Pattern LENGTH = Pattern.compile("\"lengthSeconds\":\"(\\d+)\"");
    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9_-]{11}");

    private HubermanList() { }

    static Map<String, Integer> parse(String text) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String line : text.split("\n")) {
            String[] f = line.trim().split("\t");
            if (f.length < 2 || !VALID_ID.matcher(f[0]).matches()) continue;
            try { m.put(f[0], Integer.parseInt(f[1].trim())); } catch (NumberFormatException ignored) { }
        }
        return m;
    }

    static String format(Map<String, Integer> m) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Integer> e : m.entrySet()) b.append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        return b.toString();
    }

    static boolean eligible(Integer seconds) { return seconds != null && seconds >= MIN_SECONDS; }

    static int eligibleCount(Map<String, Integer> m) {
        int n = 0;
        for (Integer s : m.values()) if (eligible(s)) n++;
        return n;
    }

    /**
     * Videos in the channel feed that are not known yet. Shorts (link /shorts/) and trailers or teasers
     * (by title) are left out right here; the length check later removes clips and ads.
     */
    static List<String> newFromFeed(String xml, Set<String> known) {
        List<String> out = new ArrayList<>();
        Matcher e = ENTRY.matcher(xml);
        while (e.find()) {
            String entry = e.group(1);
            Matcher id = ID.matcher(entry), link = LINK.matcher(entry), title = TITLE.matcher(entry);
            if (!id.find() || known.contains(id.group(1))) continue;
            if (!link.find() || !link.group(1).contains("/watch?v=")) continue;
            String t = title.find() ? title.group(1).toLowerCase() : "";
            if (t.contains("trailer") || t.contains("teaser")) continue;
            out.add(id.group(1));
        }
        return out;
    }

    /** Length of a video from its YouTube watch page; -1 if not found, 0 for live or upcoming videos. */
    static int lengthFromWatchPage(String html) {
        Matcher m = LENGTH.matcher(html);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /**
     * Random episode that was not chosen before. When every episode has been chosen once, a new round
     * starts (the history is cleared, only the last one stays excluded). Adds the choice to played.
     * Returns null if there is no episode at all.
     */
    static String pick(Map<String, Integer> m, Set<String> played, String last, Random r) {
        List<String> open = new ArrayList<>();
        for (Map.Entry<String, Integer> e : m.entrySet())
            if (eligible(e.getValue()) && !played.contains(e.getKey())) open.add(e.getKey());
        if (open.isEmpty()) {
            played.clear();
            for (Map.Entry<String, Integer> e : m.entrySet())
                if (eligible(e.getValue()) && !e.getKey().equals(last)) open.add(e.getKey());
            if (open.isEmpty() && last != null && eligible(m.get(last))) open.add(last);
        }
        if (open.isEmpty()) return null;
        String id = open.get(r.nextInt(open.size()));
        played.add(id);
        return id;
    }
}
